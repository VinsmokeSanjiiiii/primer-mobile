
/*
//flexible code for 1080 and 720
package com.example.primer3;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(@NonNull Context newBase) {
        Resources res = newBase.getResources();
        Configuration originalConfig = res.getConfiguration();

        int smallestWidthDp = originalConfig.smallestScreenWidthDp;
        float divisor = (smallestWidthDp > 410) ? 330f : 490f;

        int forcedWidthPixels  = 900;
        int forcedHeightPixels = 2000;
        float forcedDensity    = forcedWidthPixels / divisor;

        Configuration overrideConfig = new Configuration(originalConfig);
        overrideConfig.densityDpi     = (int) (forcedDensity * 120);
        overrideConfig.screenWidthDp  = (int) (forcedWidthPixels  / forcedDensity);
        overrideConfig.screenHeightDp = (int) (forcedHeightPixels / forcedDensity);

        Context context = newBase.createConfigurationContext(overrideConfig);
        super.attachBaseContext(context);
    }
}

 */





//(fixed 1080p size)
package com.example.primer3;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.util.DisplayMetrics;
import androidx.appcompat.app.AppCompatActivity;

public class BaseActivity extends AppCompatActivity {

 @Override
    protected void attachBaseContext(Context newBase) {
        Resources res = newBase.getResources();
        Configuration config = new Configuration(res.getConfiguration());

        int forcedWidthPixels = 1080;
        int forcedHeightPixels = 1900;

        float forcedDensity = forcedWidthPixels / 490f;
        config.densityDpi = (int) (forcedDensity * 140);

        config.screenWidthDp = (int) (forcedWidthPixels / forcedDensity);
        config.screenHeightDp = (int) (forcedHeightPixels / forcedDensity);

        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }
}
