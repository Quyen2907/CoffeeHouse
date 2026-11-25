package com.coffeehouse.utils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Các hàm kiểm tra dữ liệu đầu vào dùng chung cho các form. */
public final class Validator {
    private Validator() {}

    public static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Số điện thoại gồm 9-11 chữ số (khớp CHECK trong SQL). */
    public static boolean isPhone(String s) {
        return s != null && s.matches("\\d{9,11}");
    }

    public static LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim(), DATE_FMT);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    public static String formatDate(LocalDate d) {
        return d == null ? "" : d.format(DATE_FMT);
    }

    /** Đọc số tiền không âm; trả về null nếu sai định dạng. Chấp nhận dấu phẩy/chấm ngăn cách hàng nghìn. */
    public static BigDecimal parseMoney(String s) {
        if (isBlank(s)) return null;
        try {
            BigDecimal v = new BigDecimal(s.trim().replace(",", "").replace(".", ""));
            return v.signum() < 0 ? null : v;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
