package app.clone.workprofile;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import androidx.core.content.FileProvider;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.UUID;

/** Clone MVP: create a managed work profile and import user-selected personal photos. */
public class MainActivity extends Activity {
    private static final int REQUEST_CREATE_PROFILE = 4101;
    private static final int REQUEST_PICK_IMAGES = 4102;

    private final int ink = Color.rgb(31, 39, 37);
    private final int muted = Color.rgb(106, 117, 112);
    private final int accent = Color.rgb(49, 92, 86);
    private final int canvas = Color.rgb(247, 248, 247);
    private LinearLayout page;
    private LinearLayout photoGrid;
    private TextView photoCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        renderScreen();
        handleIncomingShare(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingShare(intent);
    }

    private boolean isCloneWorkProfile() {
        DevicePolicyManager policy =
                (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        return policy != null && policy.isProfileOwnerApp(getPackageName());
    }

    private void renderScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(canvas);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(32));
        scroll.addView(page);
        setContentView(scroll);

        TextView wordmark = text("Clone", 30, ink, true);
        page.addView(wordmark);
        TextView tagline = text("A separate space. On your device.", 14, muted, false);
        LinearLayout.LayoutParams taglineParams = params(-1, -2);
        taglineParams.topMargin = dp(4);
        page.addView(tagline, taglineParams);

        View gap = new View(this);
        page.addView(gap, params(1, dp(26)));

        if (isCloneWorkProfile()) {
            renderWorkProfile();
        } else {
            renderPersonalProfile();
        }
    }

    private void renderPersonalProfile() {
        addStatusCard("PERSONAL PROFILE", "Clone is ready to create a separate Android work profile.", false);

        addSectionTitle("Your workspace");
        addBody("Android keeps work apps and their data separate from your personal apps. Clone uses the built-in Android work-profile system; it does not copy or inspect your personal data.");

        Button create = primaryButton("Create work profile");
        LinearLayout.LayoutParams buttonParams = params(-1, dp(54));
        buttonParams.topMargin = dp(22);
        page.addView(create, buttonParams);
        create.setOnClickListener(v -> beginProvisioning());

        addBody("Android will show its own setup screens. You may be asked to confirm creation of the work profile. When setup finishes, open the Clone icon with the small briefcase badge.");

        addSectionTitle("Personal photos stay personal");
        addBody("To bring a picture into Clone, open Clone inside the work profile and choose it from the system photo picker. Only the pictures you select are copied into the work profile.");
    }

    private void renderWorkProfile() {
        addStatusCard("WORK PROFILE ACTIVE", "Clone is running inside its isolated Android work profile.", true);

        addSectionTitle("Bring in personal photos");
        addBody("Choose pictures from your personal profile. Clone keeps a separate copy here. Use Share on a photo to send it to an app inside this work profile.");

        Button choose = primaryButton("Choose photos");
        LinearLayout.LayoutParams buttonParams = params(-1, dp(54));
        buttonParams.topMargin = dp(18);
        page.addView(choose, buttonParams);
        choose.setOnClickListener(v -> openPersonalPhotoPicker());

        addSmallNote("You choose what is shared. Clone does not scan your personal gallery.");

        addSectionTitle("Imported photos");
        photoCount = text("", 13, muted, false);
        page.addView(photoCount);
        photoGrid = new LinearLayout(this);
        photoGrid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gridParams = params(-1, -2);
        gridParams.topMargin = dp(12);
        page.addView(photoGrid, gridParams);
        refreshPhotoGrid();
    }

    private void beginProvisioning() {
        PackageManager pm = getPackageManager();
        if (!pm.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)) {
            showMessage("This Android device does not support managed work profiles.");
            return;
        }

        DevicePolicyManager policy =
                (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (policy == null || !policy.isProvisioningAllowed(
                DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)) {
            showMessage("Android is not allowing a new work profile right now. A work profile may already exist, or the device manufacturer may have disabled this feature.");
            return;
        }

        ComponentName admin = new ComponentName(this, CloneAdminReceiver.class);
        Intent provision = new Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
        provision.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, admin);
        provision.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false);
        try {
            startActivityForResult(provision, REQUEST_CREATE_PROFILE);
        } catch (ActivityNotFoundException | SecurityException exception) {
            showMessage("Android could not start work-profile setup on this device.");
        }
    }

    private void openPersonalPhotoPicker() {
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
        pick.setType("image/*");
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(pick, REQUEST_PICK_IMAGES);
        } catch (ActivityNotFoundException exception) {
            showMessage("No compatible image picker is available. You can also open your personal Gallery, select pictures, and use Share > Clone.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CREATE_PROFILE) {
            if (resultCode == RESULT_OK) {
                showMessage("Android has started work-profile setup. When it finishes, open the Clone app with the briefcase badge.");
            } else {
                showMessage("Work-profile setup was cancelled or could not be completed.");
            }
            return;
        }
        if (requestCode == REQUEST_PICK_IMAGES && resultCode == RESULT_OK && data != null) {
            importPickerResult(data);
        }
    }

    private void importPickerResult(Intent data) {
        int imported = 0;
        ClipData clips = data.getClipData();
        if (clips != null) {
            for (int i = 0; i < clips.getItemCount(); i++) {
                Uri uri = clips.getItemAt(i).getUri();
                if (uri != null && copyIntoWorkStorage(uri)) imported++;
            }
        } else if (data.getData() != null) {
            if (copyIntoWorkStorage(data.getData())) imported++;
        }
        afterImport(imported);
    }

    private void handleIncomingShare(Intent intent) {
        if (intent == null || !isCloneWorkProfile()) return;
        String action = intent.getAction();
        if (Intent.ACTION_SEND.equals(action) && intent.getType() != null
                && intent.getType().startsWith("image/")) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) afterImport(copyIntoWorkStorage(uri) ? 1 : 0);
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action) && intent.getType() != null
                && intent.getType().startsWith("image/")) {
            ArrayList<Uri> streams = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            int imported = 0;
            if (streams != null) {
                for (Uri uri : streams) if (uri != null && copyIntoWorkStorage(uri)) imported++;
            }
            afterImport(imported);
        }
    }

    private boolean copyIntoWorkStorage(Uri source) {
        File directory = new File(getFilesDir(), "imported_photos");
        if (!directory.exists() && !directory.mkdirs()) return false;

        String extension = ".jpg";
        String mime = getContentResolver().getType(source);
        if (mime != null) {
            if (mime.equals("image/png")) extension = ".png";
            else if (mime.equals("image/webp")) extension = ".webp";
            else if (mime.equals("image/gif")) extension = ".gif";
            else if (mime.equals("image/heic") || mime.equals("image/heif")) extension = ".heic";
        }

        File destination = new File(directory, "clone_" + UUID.randomUUID() + extension);
        try (InputStream input = getContentResolver().openInputStream(source);
             FileOutputStream output = new FileOutputStream(destination)) {
            if (input == null) return false;
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            output.flush();
            return true;
        } catch (Exception exception) {
            destination.delete();
            return false;
        }
    }

    private void afterImport(int imported) {
        if (imported > 0) {
            Toast.makeText(this, imported + (imported == 1 ? " photo imported" : " photos imported"), Toast.LENGTH_SHORT).show();
            if (photoGrid != null) refreshPhotoGrid();
        } else {
            showMessage("No photo was imported. Check that the selected item is an image and try again.");
        }
    }

    private void refreshPhotoGrid() {
        if (photoGrid == null || photoCount == null) return;
        photoGrid.removeAllViews();
        File directory = new File(getFilesDir(), "imported_photos");
        File[] files = directory.listFiles();
        if (files == null) files = new File[0];
        java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        photoCount.setText(files.length + (files.length == 1 ? " photo stored in this work profile" : " photos stored in this work profile"));

        if (files.length == 0) {
            TextView empty = text("Your imported photos will appear here.", 14, muted, false);
            empty.setPadding(dp(14), dp(18), dp(14), dp(18));
            empty.setBackground(panelBackground(Color.WHITE, 14));
            photoGrid.addView(empty, params(-1, -2));
            return;
        }

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        for (File file : files) {
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(4), dp(4), dp(4), dp(10));

            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackground(panelBackground(Color.rgb(232, 236, 233), 10));
            image.setClipToOutline(true);
            Bitmap bitmap = decodeSampledBitmap(file.getAbsolutePath(), dp(104), dp(104));
            if (bitmap != null) image.setImageBitmap(bitmap);
            GridLayout.LayoutParams imageParams = new GridLayout.LayoutParams();
            imageParams.width = dp(96);
            imageParams.height = dp(96);
            tile.addView(image, imageParams);

            Button share = new Button(this);
            share.setText("Share");
            share.setTextSize(11);
            share.setMinHeight(dp(30));
            share.setMinimumHeight(dp(30));
            share.setPadding(0, 0, 0, 0);
            share.setTextColor(accent);
            share.setBackgroundColor(Color.TRANSPARENT);
            share.setOnClickListener(v -> sharePhotoWithWorkApp(file));
            tile.addView(share, params(dp(96), dp(32)));

            Button remove = new Button(this);
            remove.setText("Remove");
            remove.setTextSize(11);
            remove.setMinHeight(dp(30));
            remove.setMinimumHeight(dp(30));
            remove.setPadding(0, 0, 0, 0);
            remove.setTextColor(muted);
            remove.setBackgroundColor(Color.TRANSPARENT);
            remove.setOnClickListener(v -> {
                // Only the work-profile copy is deleted. The personal original is untouched.
                if (file.delete()) refreshPhotoGrid();
            });
            tile.addView(remove, params(dp(96), dp(32)));

            GridLayout.LayoutParams tileParams = new GridLayout.LayoutParams();
            tileParams.width = 0;
            tileParams.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            grid.addView(tile, tileParams);
        }
        photoGrid.addView(grid, params(-1, -2));
    }

    private void sharePhotoWithWorkApp(File file) {
        try {
            Uri contentUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".files", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType(getContentResolver().getType(contentUri) == null
                    ? "image/*" : getContentResolver().getType(contentUri));
            share.putExtra(Intent.EXTRA_STREAM, contentUri);
            share.setClipData(ClipData.newRawUri("Clone photo", contentUri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Share to a work app"));
        } catch (Exception exception) {
            showMessage("Clone could not open the work-app share menu for this photo.");
        }
    }

    private Bitmap decodeSampledBitmap(String path, int requestedWidth, int requestedHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        int sample = 1;
        while (options.outWidth / (sample * 2) >= requestedWidth
                && options.outHeight / (sample * 2) >= requestedHeight) sample *= 2;
        options.inSampleSize = sample;
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, options);
    }

    private void addStatusCard(String label, String message, boolean active) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(panelBackground(active ? Color.rgb(231, 240, 236) : Color.WHITE, 16));

        TextView status = text(label, 11, active ? accent : muted, true);
        status.setLetterSpacing(0.08f);
        card.addView(status);
        TextView detail = text(message, 16, ink, false);
        detail.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams detailParams = params(-1, -2);
        detailParams.topMargin = dp(9);
        card.addView(detail, detailParams);

        LinearLayout.LayoutParams cardParams = params(-1, -2);
        cardParams.bottomMargin = dp(24);
        page.addView(card, cardParams);
    }

    private void addSectionTitle(String value) {
        TextView view = text(value, 19, ink, true);
        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(8);
        p.bottomMargin = dp(8);
        page.addView(view, p);
    }

    private void addBody(String value) {
        TextView view = text(value, 14, muted, false);
        view.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams p = params(-1, -2);
        p.bottomMargin = dp(14);
        page.addView(view, p);
    }

    private void addSmallNote(String value) {
        TextView view = text(value, 12, muted, false);
        view.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(10);
        p.bottomMargin = dp(14);
        page.addView(view, p);
    }

    private Button primaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(Color.WHITE);
        button.setBackground(panelBackground(accent, 14));
        button.setElevation(dp(1));
        return button;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable panelBackground(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
