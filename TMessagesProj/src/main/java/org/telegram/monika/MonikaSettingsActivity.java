package org.telegram.monika;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;

/** Màn "Monigram" trong Cài đặt: công tắc bong bóng chat + đổi nhanh ngôn ngữ. */
public class MonikaSettingsActivity extends BaseFragment {
    private LinearLayout list;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(MonikaStrings.t("title"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        fragmentView = root;
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        ScrollView scroll = new ScrollView(context);
        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        build(context);
        return fragmentView;
    }

    private void build(Context context) {
        list.removeAllViews();

        addHeader(context, MonikaStrings.t("sec_bubble"));
        if (MonikaSettings.bubblesSupported()) {
            TextCheckCell toggle = new TextCheckCell(context);
            toggle.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            toggle.setTextAndCheck(MonikaStrings.t("bubble_toggle"), SharedConfig.chatBubbles, true);
            toggle.setOnClickListener(v -> {
                boolean on = !SharedConfig.chatBubbles;
                MonikaSettings.setChatBubbles(on);
                toggle.setChecked(on);
                if (on && !MonikaSettings.systemAllowsBubbles(context)) {
                    askOpenSystemSettings(context);
                }
                build(context);
            });
            list.addView(toggle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            TextSettingsCell system = new TextSettingsCell(context);
            system.setBackground(Theme.getSelectorDrawable(true));
            system.setTextAndValue(MonikaStrings.t("bubble_system"),
                    MonikaStrings.t(MonikaSettings.systemAllowsBubbles(context) ? "sys_on" : "sys_off"), false);
            system.setOnClickListener(v -> openSystemBubbleSettings(context));
            list.addView(system, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            addInfo(context, MonikaStrings.t("bubble_info"));
        } else {
            addInfo(context, MonikaStrings.t("bubble_need_os"));
        }

        addHeader(context, MonikaStrings.t("sec_lang"));
        TextSettingsCell lang = new TextSettingsCell(context);
        lang.setBackground(Theme.getSelectorDrawable(true));
        lang.setTextAndValue(MonikaStrings.t("lang_row"), currentLanguageValue(), false);
        lang.setOnClickListener(v -> showLanguageDialog(context));
        list.addView(lang, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        addInfo(context, MonikaStrings.t("lang_info"));
    }

    private String currentLanguageValue() {
        switch (MonikaLocale.getMode()) {
            case MonikaLocale.VI:
                return MonikaStrings.t("lang_vi");
            case MonikaLocale.EN:
                return MonikaStrings.t("lang_en");
            case MonikaLocale.OTHER:
                return LocaleController.getCurrentLanguageName();
            default:
                return MonikaStrings.t("lang_auto");
        }
    }

    private void showLanguageDialog(Context context) {
        CharSequence[] items = new CharSequence[]{
                MonikaStrings.t("lang_auto"), MonikaStrings.t("lang_vi"), MonikaStrings.t("lang_en")};
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(MonikaStrings.t("lang_row"));
        builder.setItems(items, (dialog, which) -> {
            MonikaLocale.setMode(which == 1 ? MonikaLocale.VI : which == 2 ? MonikaLocale.EN : MonikaLocale.AUTO);
            build(context);
        });
        showDialog(builder.create());
    }

    private void askOpenSystemSettings(Context context) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(MonikaStrings.t("bubble_dialog_title"));
        builder.setMessage(MonikaStrings.t("bubble_dialog_msg"));
        builder.setPositiveButton(MonikaStrings.t("btn_open"), (dialog, which) -> openSystemBubbleSettings(context));
        builder.setNegativeButton(MonikaStrings.t("btn_later"), null);
        showDialog(builder.create());
    }

    private void openSystemBubbleSettings(Context context) {
        try {
            Intent intent = new Intent(Build.VERSION.SDK_INT >= 31
                    ? Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS
                    : Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
            getParentActivity().startActivity(intent);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (list != null && getParentActivity() != null) {
            build(getParentActivity());
        }
    }

    private void addHeader(Context context, String text) {
        HeaderCell cell = new HeaderCell(context);
        cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cell.setText(text);
        list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addInfo(Context context, String text) {
        TextInfoPrivacyCell cell = new TextInfoPrivacyCell(context);
        cell.setBackground(Theme.getThemedDrawableByKey(context, R.drawable.greydivider, Theme.key_windowBackgroundGrayShadow));
        cell.setText(text);
        list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }
}
