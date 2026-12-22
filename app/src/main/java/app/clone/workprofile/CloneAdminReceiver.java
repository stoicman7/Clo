package app.clone.workprofile;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

/** Device Policy Controller receiver for Clone's managed work profile. */
public class CloneAdminReceiver extends DeviceAdminReceiver {
    private static final String TAG = "CloneAdmin";

    @Override
    public void onProfileProvisioningComplete(Context context, Intent intent) {
        super.onProfileProvisioningComplete(context, intent);
        configureWorkProfile(context);
    }

    static void configureWorkProfile(Context context) {
        DevicePolicyManager policy =
                (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName admin = new ComponentName(context, CloneAdminReceiver.class);

        if (policy == null || !policy.isProfileOwnerApp(context.getPackageName())) {
            Log.w(TAG, "Clone is not the owner of this profile; skipping profile configuration.");
            return;
        }

        try {
            policy.setProfileName(admin, "Clone");
            // Provisioning creates the managed profile in a disabled state on
            // some Android flows; explicitly activate it after naming it.
            policy.setProfileEnabled(admin);

            // A work-profile app can ask the parent (personal) profile to handle
            // the system image picker. The picker returns a content:// URI for
            // the files explicitly selected by the user.
            addImageIntentFilter(policy, admin, Intent.ACTION_GET_CONTENT,
                    DevicePolicyManager.FLAG_MANAGED_CAN_ACCESS_PARENT);
            addImageIntentFilter(policy, admin, Intent.ACTION_OPEN_DOCUMENT,
                    DevicePolicyManager.FLAG_MANAGED_CAN_ACCESS_PARENT);

            // Also support the familiar Personal Gallery > Share > Clone route.
            addImageIntentFilter(policy, admin, Intent.ACTION_SEND,
                    DevicePolicyManager.FLAG_PARENT_CAN_ACCESS_MANAGED);
            addImageIntentFilter(policy, admin, Intent.ACTION_SEND_MULTIPLE,
                    DevicePolicyManager.FLAG_PARENT_CAN_ACCESS_MANAGED);
        } catch (SecurityException | IllegalArgumentException exception) {
            Log.e(TAG, "Could not configure all Clone profile-sharing routes.", exception);
        }
    }

    private static void addImageIntentFilter(
            DevicePolicyManager policy,
            ComponentName admin,
            String action,
            int direction) {
        try {
            IntentFilter filter = new IntentFilter(action);
            filter.addCategory(Intent.CATEGORY_DEFAULT);
            filter.addCategory(Intent.CATEGORY_OPENABLE);
            filter.addDataType("image/*");
            policy.addCrossProfileIntentFilter(admin, filter, direction);
        } catch (IntentFilter.MalformedMimeTypeException exception) {
            Log.e(TAG, "Invalid image MIME filter for " + action, exception);
        }
    }
}
