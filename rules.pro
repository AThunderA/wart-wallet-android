-keep class community.wart.beta.Main { *; }
-keepattributes InnerClasses,EnclosingMethod,Signature
-dontwarn com.fasterxml.jackson.**
-dontwarn org.slf4j.**
-dontwarn org.web3j.**
-dontwarn javax.naming.**
-dontwarn java.lang.management.**
-dontwarn javax.security.auth.kerberos.**

# Android EnumMap resolves values() reflectively when ZXing attaches result metadata.
-keep enum com.google.zxing.ResultMetadataType { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
