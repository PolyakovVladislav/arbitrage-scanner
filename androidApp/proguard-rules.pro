# Project-specific R8/ProGuard rules.
# Keep this file present because release/staging buildTypes reference it.

# Gson TypeToken - required for Gate API and other libraries using Gson with generics.
# Without these rules, R8 strips generic signatures and causes:
# IllegalStateException: TypeToken must be created with a type argument
-keepattributes Signature
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Gate API models - preserve for Gson deserialization
-keep class io.gate.gateapi.models.** { *; }
-keep class io.gate.gateapi.ApiResponse { *; }
