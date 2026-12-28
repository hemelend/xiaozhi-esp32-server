package xiaozhi.common.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Date processing
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public class DateUtils {
    /**
     * Time Format(yyyy-MM-dd)
     */
    public final static String DATE_PATTERN = "yyyy-MM-dd";
    /**
     * Time Format(yyyy-MM-dd HH:mm:ss)
     */
    public final static String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    public final static String DATE_TIME_MILLIS_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS";


    /**
     * Date Formatting Date format is:yyyy-MM-dd
     *
     * @param date Date
     * @return Backyyyy-MM-ddFormat Date
     */
    public static String format(Date date) {
        return format(date, DATE_PATTERN);
    }

    /**
     * Date Formatting Date format is:yyyy-MM-dd
     *
     * @param date    Date
     * @param pattern Format,Like:DateUtils.DATE_TIME_PATTERN
     * @return Backyyyy-MM-ddFormat Date
     */
    public static String format(Date date, String pattern) {
        if (date != null) {
            SimpleDateFormat df = new SimpleDateFormat(pattern);
            return df.format(date);
        }
        return null;
    }

    /**
     * Date Resolution
     *
     * @param date    Date
     * @param pattern Format,Like:DateUtils.DATE_TIME_PATTERN
     * @return BackDate
     */
    public static Date parse(String date, String pattern) {
        try {
            return new SimpleDateFormat(pattern).parse(date);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }


    public static String getDateTimeNow() {
        return getDateTimeNow(DATE_TIME_PATTERN);
    }

    public static String getDateTimeNow(String pattern) {
        return format(new Date(), pattern);
    }

    public static String millsToSecond(long mills) {
        return String.format("%.3f", mills / 1000.0);
    }

    /**
     * Get a short time string:10Back just a second ago.,How many seconds ago?,A few hours ago.,More than a week to the day of the year
     * @param date
     * @return
     */
    public static String getShortTime(Date date) {
        if (date == null) {
            return null;
        }
        // Will Date Convert to Instant
        LocalDateTime localDateTime = date.toInstant()
                // Get System Default Timezone
                .atZone(ZoneId.systemDefault())
                // Convert to LocalDateTime
                .toLocalDateTime();
        // Current Time
        LocalDateTime now = LocalDateTime.now();
        // Time difference,in seconds
        long secondsBetween = ChronoUnit.SECONDS.between(localDateTime, now);

        if (secondsBetween <= 10) {
            return "Just now.";
        } else if (secondsBetween < 60) {
            return secondsBetween + "secondsFront";
        } else if (secondsBetween < 60 * 60) {
            return secondsBetween / 60 + "MinuteFront";
        } else if (secondsBetween < 86400) {
            return secondsBetween / 3600 + "HourFront";
        } else if (secondsBetween < 604800) {
            return secondsBetween / 86400 + "DayFront";
        } else {
            // More than a week.,Show full date time
            return format(date,DATE_TIME_PATTERN);
        }
    }
}
