package com.hibegin.common.dao;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class ResultValueConvertUtils {

    private static final DateTimeFormatter dateTimeFormatter = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm")
            .optionalStart()
            .appendPattern(":ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .optionalEnd()
            // ISO offsets follow the time directly. Legacy WebAPI rows include a space.
            .appendPattern("[ ][XXX][XX][X]")
            .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
            .toFormatter(Locale.ROOT);

    /**
     * 将输入的一个时间类型的数据，转化为时间戳格式
     * 1. String
     * 2. Date/LocalDateTime
     * 3. Number ，返回 long 值
     *
     * @param date
     * @return
     */
    public static Long parseDate(Object date) {
        if (Objects.isNull(date)) {
            return null;
        }
        if (date instanceof String) {
            if (((String) date).trim().isEmpty()) {
                return null;
            }
            String dateStr = ((String) date).trim().replace('T', ' ');
            if (dateStr.contains(":")) {
                TemporalAccessor parsed = dateTimeFormatter.parse(dateStr);
                if (parsed.isSupported(ChronoField.OFFSET_SECONDS)) {
                    return OffsetDateTime.from(parsed).toInstant().toEpochMilli();
                }
                return LocalDateTime.from(parsed).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            }
            try {
                return new SimpleDateFormat("yyyy-MM-dd").parse(dateStr).getTime();
            } catch (ParseException e) {
                throw new RuntimeException(e);
            }
        } else if (date instanceof OffsetDateTime) {
            return ((OffsetDateTime) date).toInstant().toEpochMilli();
        } else if (date instanceof LocalDateTime) {
            return ((LocalDateTime) date).atZone(ZoneId.systemDefault())
                    .toInstant().toEpochMilli();
        } else if (date instanceof Date) {
            return ((Date) date).getTime();
        } else if (date instanceof Number) {
            return ((Number) date).longValue();
        }
        return null;
    }

    public static String formatDate(Object date, String format) {
        Long time = parseDate(date);
        if (Objects.isNull(time)) {
            if (Objects.isNull(date)) {
                return "";
            }
            return date.toString();
        }
        OffsetDateTime offsetDateTime = new Date(time).toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
        return offsetDateTime.format(DateTimeFormatter.ofPattern(format));
    }

    public static void main(String[] args) {
        Object[] samples = {
                "2024-12-31 16:00:00 +08:00",
                "2024-12-31 16:00:00 +0800",
                "2024-12-31 16:00:00 +08",
                "2024-12-31 16:00:00Z",
                "2024-12-31 16:00:00",
                "2024-12-31",
                "2024-12-31T16:00:00",
                "2024-12-31T16:00:00+08:00",
                System.currentTimeMillis(),
        };
        for (Object sample : samples) {
            Long a = parseDate(sample);
            if (a != null) {
                //System.out.println("parseDate(" + sample + ") = " + new Date(a));
            } else {
                //System.out.println("parseDate(" + sample + ") error");
            }
            System.out.println("formatDate(" + sample + ") = " + formatDate(sample, "yyyy_MM_dd HH:mm:ss"));
        }
    }

    public static boolean toBoolean(Object value) {
        if (Objects.equals(value + "", 1 + "")) {
            return true;
        } else if (Objects.equals(value + "", "1.0")) {
            return true;
        } else if (Objects.equals(value + "", "on")) {
            return true;
        } else if (Objects.equals(value + "", "true")) {
            return true;
        }
        return Objects.equals(value, true);
    }
}
