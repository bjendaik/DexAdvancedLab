package com.dexadvanced.sdk;

import java.util.*;

public class CoreSdkSmoke {
    static final Set<String> SHARED = Set.of("mock.display"), FREE = Set.of("mock.camera");
    static class Fake implements ModulePlugin {
        final String id; final Set<String> needs; boolean failStart, failStop, running; int api = 1;
        Fake(String id, Set<String> needs) { this.id=id; this.needs=needs; }
        public String id(){ return id; }
        public int apiVersion(){ return api; }
        public Set<String> requiredResources(){ return needs; }
        public void start() throws Exception { running=true; if(failStart) throw new Exception("start failed"); }
        public void stop() throws Exception { if(failStop) throw new Exception("stop failed"); running=false; }
    }
    interface Checked { void run() throws Exception; }
    static void check(boolean ok, String name) { if(!ok) throw new AssertionError(name); System.out.println("PASS: "+name); }
    static void expect(Checked call, String name) throws Exception { boolean failed=false; try {call.run();} catch(Exception e){failed=true;} check(failed,name); }
    public static void main(String[] args) throws Exception {
        ResourceManager r = new ResourceManager();
        ModuleLifecycle m = new ModuleLifecycle(r);
        Fake a=new Fake("a",SHARED), b=new Fake("b",SHARED), c=new Fake("c",FREE);
        m.start("a",SHARED,a); m.start("c",FREE,c);
        check(a.running && c.running && m.leases().size()==2,"independent modules run concurrently");
        expect(()->m.start("b",SHARED,b),"conflicting module blocked");
        check(!b.running && m.state("a")==ModuleLifecycle.State.RUNNING,"conflict does not stop current owner");
        check(r.acquire("multi",Set.of("mock.extra","mock.display"))!=null && !m.leases().containsKey("mock.extra"),"atomic multi-resource acquisition");
        m.stop("a"); m.start("b",SHARED,b);
        check(b.running && c.running && "b".equals(m.leases().get("mock.display")),"stop releases lease; waiting module can start");
        m.stop("c"); check(b.running && m.leases().size()==1,"stop is isolated");
        m.stop("b"); check(m.leases().isEmpty(),"all leases released");
        Fake bad=new Fake("bad",SHARED); bad.api=99;
        expect(()->m.start("bad",SHARED,bad),"wrong SDK rejected");
        expect(()->m.start("bad",FREE,new Fake("bad",SHARED)),"wrong declared resources rejected");
        Fake failing=new Fake("failing",SHARED); failing.failStart=true;
        expect(()->m.start("failing",SHARED,failing),"start failure reported");
        check(!failing.running && m.leases().isEmpty(),"failed start rolls back after successful cleanup");
        Fake stuck=new Fake("stuck",SHARED); stuck.failStart=true; stuck.failStop=true;
        expect(()->m.start("stuck",SHARED,stuck),"failed cleanup reported");
        check(m.state("stuck")==ModuleLifecycle.State.CLEANUP_REQUIRED && "stuck".equals(m.leases().get("mock.display")),"failed cleanup quarantines lease");
        expect(()->m.start("b",SHARED,b),"quarantine blocks conflicting module");
        stuck.failStop=false; m.stop("stuck"); m.start("b",SHARED,b); m.stop("b");
        check(m.leases().isEmpty(),"cleanup retry releases quarantine");
    }
}
