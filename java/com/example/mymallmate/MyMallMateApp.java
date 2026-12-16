package com.example.mymallmate;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/**
 * Runs for the whole app. Its only job: every time a screen starts, make sure the content
 * is shown in a centred column on tablets (see AppUtils.limitContentWidth).
 */
public class MyMallMateApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStarted(Activity activity) {
                AppUtils.limitContentWidth(activity);
            }

            // The other callbacks are required on older Android versions.
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
            }

            @Override
            public void onActivityPaused(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
            }
        });
    }
}
