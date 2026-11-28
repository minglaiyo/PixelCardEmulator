# R8 rules for PixelCardEmulator.
#
# The NFC emulation reaches OEM extension APIs through reflection, but always on
# framework classes (NfcAdapter and its extension), which R8 never touches. The
# libraries in use (Compose, Shizuku, libadb-android) ship their own consumer
# rules, so only the JNI and provider edges need help here.

# JNI registration looks native method names up on the class, so their names
# must survive obfuscation (Conscrypt's JNI bridge and any other JNI user).
-keepclasseswithmembernames class * {
    native <methods>;
}

# Conscrypt is optional at compile time for libadb-android; silence the
# references to the parts of it and BouncyCastle that may be absent.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
