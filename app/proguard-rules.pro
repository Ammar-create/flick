# Proguard rules for flick

-keep class app.cash.quickjs.** { *; }
-keep class dev.rikka.shizuku.** { *; }
-keep class me.ammar.flick.data.** { *; }

# QuickJS binds HostBridgeInterface with java.lang.reflect.Proxy, so the type
# handed to QuickJs.set() must still be an interface at runtime. R8 merges
# single-implementation interfaces into their class by default, which made the
# release build fail with "Only interfaces can be bound. Received: class ...".
-keep interface me.ammar.flick.engine.HostBridgeInterface { *; }
-keep class * implements me.ammar.flick.engine.HostBridgeInterface { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod

# JSON models are looked up by name through kotlinx.serialization.
-keep class me.ammar.flick.model.** { *; }
-keep class me.ammar.flick.service.overlay.OverlayMenuConfig { *; }
-keep class me.ammar.flick.service.overlay.OverlayMenuItem { *; }
