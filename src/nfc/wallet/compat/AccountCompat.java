
package nfc.wallet.compat;

import android.content.Context;

import io.github.libxposed.api.XposedInterface;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.concurrent.atomic.AtomicBoolean;

final class AccountCompat {

    private static final String OWNER =
            "com.platform.usercenter.utils.AcBootGuideUtils";

    private static final String MISSING_CLASS =
            "com.oplus.os.OplusBuild";

    private static final String MISSING_METHOD =
            "getOplusOSVERSION";

    private static final AtomicBoolean loggedFallback =
            new AtomicBoolean(false);

    private AccountCompat() {
        // No instances.
    }

    static void install(XposedInterface api, ClassLoader loader) {

        int hooked = 0;

        // 导航栏判断
        hooked += hook(
                api,
                loader,
                "needHideNavigationBar"
        );

        // 返回按钮判断
        hooked += hook(
                api,
                loader,
                "needHideReturnButton"
        );

        if (hooked == 0) {
            WalletHooks.log(
                    api,
                    "Account compat: no hook points installed"
            );
        } else {
            WalletHooks.log(
                    api,
                    "Account compat hooks installed: " + hooked
            );
        }
    }

    private static int hook(
            XposedInterface api,
            ClassLoader loader,
            String name
    ) {

        final Method target;

        // 查找目标方法
        try {
            Class<?> owner = Class.forName(
                    OWNER,
                    false,
                    loader
            );

            target = owner.getDeclaredMethod(
                    name,
                    Context.class
            );

        } catch (Throwable error) {

            WalletHooks.log(
                    api,
                    "Account compat: cannot find "
                            + name + ": " + error
            );

            return 0;
        }

        // 确认方法签名
        if (!Modifier.isStatic(target.getModifiers())) {

            WalletHooks.log(
                    api,
                    "Account compat: " + name
                            + " is not static"
            );

            return 0;
        }

        Class<?> returnType = target.getReturnType();

        if (returnType != boolean.class
                && returnType != Boolean.class) {

            WalletHooks.log(
                    api,
                    "Account compat: unexpected return type: "
                            + name + " -> "
                            + returnType.getName()
            );

            return 0;
        }

        // 安装 Hook
        api.hook(target)
                .setId("account." + name)
                .intercept(chain -> {

                    try {

                        return chain.proceed();

                    } catch (NoClassDefFoundError
                             | NoSuchMethodError error) {

                        String message = error.getMessage();

                        boolean expected =
                                message != null
                                && message.contains(MISSING_CLASS)
                                && (
                                    error instanceof NoClassDefFoundError
                                    || message.contains(MISSING_METHOD)
                                );

                        // 不是目标错误，继续抛出
                        if (!expected) {
                            throw error;
                        }

                        // 记录一次兼容日志
                        if (loggedFallback.compareAndSet(
                                false,
                                true
                        )) {

                            WalletHooks.log(
                                    api,
                                    "Account compat: missing "
                                            + "OplusBuild API; "
                                            + "neutralised "
                                            + name
                            );
                        }

                        // 导航栏和返回按钮判断均返回 false
                        return Boolean.FALSE;
                    }
                });

        WalletHooks.log(
                api,
                "Account compat: hooked " + name
        );

        return 1;
    }
}
