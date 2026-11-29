package org.telegram.ui.ActionBar;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Cầu nối đăng ký theme Monigram (Ocean sáng / Ocean Night tối).
 * File MỚI nằm cùng package ActionBar vì Theme.ThemeInfo có constructor package-private.
 * Màu nằm trong assets/monika_day.attheme và monika_night.attheme (sinh bằng scripts/gen-monika-themes.py).
 */
public final class MonikaThemes {

    public static final String DAY = "Monigram Day";
    public static final String NIGHT = "Monigram Night";

    private MonikaThemes() {
    }

    /** Thêm 2 theme vào danh sách của Theme; trả về {themeSáng, themeTối} để Theme đặt làm mặc định. */
    static Theme.ThemeInfo[] install(ArrayList<Theme.ThemeInfo> themes, HashMap<String, Theme.ThemeInfo> themesDict) {
        Theme.ThemeInfo day = create(DAY, "monika_day.attheme", 0);
        Theme.ThemeInfo night = create(NIGHT, "monika_night.attheme", 0);
        themes.add(day);
        themes.add(night);
        themesDict.put(DAY, day);
        themesDict.put(NIGHT, night);
        return new Theme.ThemeInfo[]{day, night};
    }

    private static Theme.ThemeInfo create(String name, String assetName, int sortIndex) {
        Theme.ThemeInfo info = new Theme.ThemeInfo();
        info.name = name;
        info.assetName = assetName;
        info.sortIndex = sortIndex;
        return info;
    }
}
