package ng.com.mkmovies.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Keep navigation and deep links on the app's own HTTPS origin. */
final class AppRoute {
    static final String ACCOUNT = "https://mkmovies.com.ng/account/";
    static final String SUPPORT = "https://mkmovies.com.ng/?mk_support=whatsapp";
    private static final Pattern SUPPORT_NUMBER = Pattern.compile("\"([1-9][0-9]{7,14})\"");
    private static final Pattern CHECKOUT = Pattern.compile(
            "(?:^|/)(?:pay|payment|payments|payment-callback|bank-transfer|checkout|paystack|flutterwave|redeem-code|apk-download)(?:[/?#&]|$)"
            + "|(?:[?&])(?:mkmas_payment|mkmas_paystack_callback|mkmas_verify|mkvs_payment|mkvs_checkout|mkmas_code)="
            + "|(?:[?&])action=(?:mkmas_start_|mkmas_redeem_|mkmas_paystack_|mkvs_)"
            + "|(?:[/.])(?:paystack\\.(?:co|com)|flutterwave\\.com|paydsd\\.[a-z.]+|api\\.whatsapp\\.com|wa\\.me)(?:[/:?#]|$)");
    private static final Pattern SUBSCRIBE = Pattern.compile("^/subscribe/*$");

    static URI parse(String url) {
        if (url == null || url.indexOf('\\') >= 0) return null;
        try {
            URI u = new URI(url);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost() == null
                    || u.getRawUserInfo() != null || (u.getPort() != -1 && u.getPort() != 443)) return null;
            return u;
        } catch (Exception ignored) { return null; }
    }

    static boolean site(String url) {
        URI uri = parse(url);
        return uri != null && "mkmovies.com.ng".equalsIgnoreCase(uri.getHost());
    }

    static boolean alternative(String url) {
        URI uri = parse(url);
        if (uri == null) return true;
        String path = ("//" + uri.getHost() + uri.getPath() + "?" + uri.getQuery()).toLowerCase(Locale.US);
        return CHECKOUT.matcher(path).find();
    }

    static String command(String url) {
        if (!site(url) || alternative(url)) return null;
        URI uri = parse(url);
        String path = uri.normalize().getPath().toLowerCase(Locale.US);
        if (SUBSCRIBE.matcher(path).matches()) return "plans";
        if (!"/".equals(path) && !path.isEmpty()) return null;
        String query = uri.getQuery();
        if ("mkplay=restore".equals(query)) return "restore";
        if ("mkplay=plans".equals(query)) return "plans";
        if ("mkplay=manage".equals(query)) return "manage";
        return null;
    }

    static boolean supportTap(String origin, String url, boolean gesture, boolean redirect) {
        return gesture && !redirect && SUPPORT.equals(url) && webPage(origin);
    }

    // Only a digits-only value from the site's support metadata, never an incoming URL or message.
    static String supportNumber(String json) {
        if (json == null) return null;
        java.util.regex.Matcher match = SUPPORT_NUMBER.matcher(json);
        return match.matches() ? match.group(1) : null;
    }

    static boolean webPage(String url) {
        return !SUPPORT.equals(url) && site(url) && !alternative(url) && command(url) == null;
    }

    static String launch(String url) {
        return webPage(url) ? url : ACCOUNT;
    }

    private AppRoute() {}
}
