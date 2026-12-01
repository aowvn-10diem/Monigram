package org.telegram.monika;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;

import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Ảnh đại diện ở góc phải thanh trên danh sách chat: bấm mở trang Menu (hồ sơ), nhấn giữ đổi tài khoản. */
final class MonikaAvatarButton {
    private static final int ITEM_ID = 9002;

    private MonikaAvatarButton() {
    }

    static void attach(BaseFragment fragment, ActionBarMenu menu, int account) {
        Context context = fragment.getParentActivity();
        if (context == null) {
            context = menu.getContext();
        }
        final ActionBarMenuItem item = menu.addItemWithWidth(ITEM_ID, 0, dp(48));
        final AvatarDrawable avatarDrawable = new AvatarDrawable();
        avatarDrawable.setTextSize(dp(12));
        final BackupImageView image = new BackupImageView(context);
        image.setRoundRadius(dp(15));
        item.addView(image, LayoutHelper.createFrame(30, 30, Gravity.CENTER));
        item.setOnClickListener(v -> MonikaTabs.openMenuTab());
        item.setOnLongClickListener(v -> MonikaTabs.menuLongClick(v));
        item.setContentDescription("Menu");

        final TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
        avatarDrawable.setInfo(account, user);
        image.getImageReceiver().setCurrentAccount(account);
        final Drawable thumb = user != null && user.photo != null && user.photo.strippedBitmap != null ? user.photo.strippedBitmap : avatarDrawable;
        image.setImage(ImageLocation.getForUserOrChat(account, user, ImageLocation.TYPE_SMALL), "50_50", ImageLocation.getForUserOrChat(user, ImageLocation.TYPE_STRIPPED), "50_50", thumb, user);
    }
}
