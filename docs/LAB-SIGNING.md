# Dedicated Lab signing (owner-managed)

Never reuse DexAdvanced Classic credentials. Never commit a keystore or a Base64-encoded private key. GitHub connector cannot manage repository secrets here.
On a trusted computer with JDK 17, GitHub CLI and OpenSSL, authenticate gh as the owner, then run scripts/configure-lab-signing.sh from a reviewed Lab checkout. It creates a new PKCS12 keystore outside the repository and sets four encrypted repository secrets in bjendaik/DexAdvancedLab and a public SHA-256 certificate fingerprint variable LAB_SIGNER_SHA256. Keep an offline backup and password in a password manager. Do not send them in chat. If any Lab signing secret already exists, script refuses to overwrite; use the existing key and verify its fingerprint manually.
Settings URL: https://github.com/bjendaik/DexAdvancedLab/settings/secrets/actions
Names: LAB_KEYSTORE_BASE64, LAB_KEYSTORE_PASSWORD, LAB_KEY_ALIAS, LAB_KEY_PASSWORD.
Once configured, future builds use the same key. CI refuses a partial configuration or a mismatch against the pinned public fingerprint. Transition from the current temporary key requires uninstalling Lab once; cross-build upgrade remains an actual device test. No production release.
