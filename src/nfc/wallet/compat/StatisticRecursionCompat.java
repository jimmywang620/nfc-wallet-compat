package nfc.wallet.compat;

import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Temporary workaround for the OPPO Wallet hidden-API exception-statistics
 * recursion observed on AOSP-based ROMs.
 *
 * Wallet call chain observed in the ANR trace:
 * i9.g.g() -> NoSuchMethodError -> hideApiInvokeCallback() ->
 * ComponentStatisticManager.onHideApiInvokeException() -> statistic pipeline ->
 * i9.g.g() again.
 *
 * This hook suppresses ONLY the exception-statistics event. It does not replace
 * SystemProperties.get(), alter its return value, or suppress other statistics.
 * Remove this workaround after the underlying wrapper/API incompatibility is
 * fixed and the wallet has been retested.
 */
final class StatisticRecursionCompat {
    private static final String OWNER =
            "com.nearme.wallet.statistic.ComponentStatisticManager";
    private static final AtomicBoolean logged = new AtomicBoolean();

    private StatisticRecursionCompat() {
    }

    static void install(XposedInterface api, ClassLoader loader) {
        final Method target;
        try {
            Class<?> owner = Class.forName(OWNER, false, loader);
            target = owner.getDeclaredMethod("onHideApiInvokeException", Map.class);
        } catch (Throwable error) {
            WalletHooks.log(api,
                    "Statistic recursion compat: target unavailable: " + error);
            return;
        }

        try {
            api.hook(target)
                    .setId("wallet.statistic.hideApiInvokeException")
                    .intercept(chain -> {
                        // Deliberately do not call chain.proceed(): this event's
                        // own reporting path is what re-enters the failing API.
                        if (logged.compareAndSet(false, true)) {
                            WalletHooks.log(api,
                                    "Statistic recursion compat active: "
                                    + "suppressed onHideApiInvokeException(Map)");
                        }
                        return null; // target method has void return type
                    });
            WalletHooks.log(api,
                    "Statistic recursion compat hook installed");
        } catch (Throwable error) {
            WalletHooks.log(api,
                    "Statistic recursion compat: hook installation failed: " + error);
        }
    }
}
