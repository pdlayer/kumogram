package org.telegram.messenger;

import org.telegram.tgnet.TLRPC;

import java.util.Date;

/**
 * Profile extras: user ID, data center and an approximate registration date.
 * The date is interpolated from known (user id, registration date) points, so it is
 * only an estimate (month precision at best, rougher for accounts created after 2021).
 */
public class KumoAccountInfo {

    // {user id, unix time} sorted by id; dates must not decrease.
    private static final long[][] POINTS = {
        {1L, 1376438400L},
        {2768409L, 1383264000L},
        {7679610L, 1388448000L},
        {11538514L, 1391212000L},
        {15835244L, 1392940000L},
        {23646077L, 1393459000L},
        {38015510L, 1393632000L},
        {44634663L, 1399334000L},
        {54845238L, 1411257000L},
        {63263518L, 1414454000L},
        {101260938L, 1425600000L},
        {111220210L, 1429574000L},
        {122600695L, 1437782000L},
        {130029930L, 1441324000L},
        {133909606L, 1444176000L},
        {148670295L, 1452474000L},
        {152079341L, 1453420000L},
        {171295414L, 1457481000L},
        {181783990L, 1460246000L},
        {222021233L, 1465344000L},
        {225034354L, 1466208000L},
        {278941742L, 1473465000L},
        {285253072L, 1476835000L},
        {294851037L, 1479600000L},
        {297621225L, 1481846000L},
        {328594461L, 1482969000L},
        {337808429L, 1487707000L},
        {369669043L, 1490918000L},
        {400169472L, 1501459000L},
        {805158066L, 1563208000L},
        {1974255900L, 1634000000L},
        {5000000000L, 1643673600L},
        {6000000000L, 1675209600L},
        {7000000000L, 1706745600L},
        {8000000000L, 1738368000L},
    };

    public static long estimateRegistrationTime(long userId) {
        if (userId <= POINTS[0][0]) {
            return POINTS[0][1];
        }
        for (int i = 1; i < POINTS.length; i++) {
            if (userId <= POINTS[i][0]) {
                long[] a = POINTS[i - 1];
                long[] b = POINTS[i];
                double t = (double) (userId - a[0]) / (double) (b[0] - a[0]);
                return a[1] + (long) (t * (b[1] - a[1]));
            }
        }
        // Newer than the last known point: extrapolate with the last slope, never past "now".
        long[] a = POINTS[POINTS.length - 2];
        long[] b = POINTS[POINTS.length - 1];
        double slope = (double) (b[1] - a[1]) / (double) (b[0] - a[0]);
        long estimate = b[1] + (long) ((userId - b[0]) * slope);
        return Math.min(estimate, System.currentTimeMillis() / 1000L);
    }

    public static int getDcId(TLRPC.User user) {
        if (user != null && user.photo != null) {
            return user.photo.dc_id;
        }
        return 0;
    }

    public static String formatIdDc(TLRPC.User user) {
        if (user == null) {
            return "";
        }
        int dc = getDcId(user);
        if (dc <= 0) {
            // DC is only known from the profile photo; show just the ID otherwise.
            return "ID " + user.id;
        }
        return LocaleController.formatString(R.string.KumoIdDc, String.valueOf(user.id), String.valueOf(dc));
    }

    public static String formatRegistration(TLRPC.User user) {
        if (user == null) {
            return "";
        }
        long time = estimateRegistrationTime(user.id);
        String date = LocaleController.getInstance().getFormatterMonthYear().format(new Date(time * 1000L));
        return LocaleController.formatString(R.string.KumoRegisteredApprox, date);
    }
}
