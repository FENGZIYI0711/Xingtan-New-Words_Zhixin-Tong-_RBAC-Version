package com.example.testsupport;

import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

public final class H2Functions {

    private H2Functions() {
    }

    public static String dateFormat(Timestamp value, String mysqlPattern) {
        if (value == null || mysqlPattern == null) {
            return null;
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(toJavaPattern(mysqlPattern));
        return value.toLocalDateTime().format(formatter);
    }

    private static String toJavaPattern(String mysqlPattern) {
        return mysqlPattern
                .replace("%Y", "yyyy")
                .replace("%m", "MM")
                .replace("%d", "dd")
                .replace("%H", "HH")
                .replace("%i", "mm")
                .replace("%s", "ss");
    }
}
