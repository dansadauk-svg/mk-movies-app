package ng.com.mkmovies.app;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Build-time choice of checkout. The Play edition keeps AppRoute's original rules. */
final class CheckoutRoutes {
    private final boolean play;
    private static final Pattern RETURN = Pattern.compile(
            "(^|&)(mkvs_payment=[a-z_]+|mkmas_payment=callback|mkmas_paystack_callback=[^&]+)(&|$)");
    private static final Pattern RETURN_FIELD = Pattern.compile(
            "(?:mkvs_payment|mkmas_paystack_callback|order_id|reference|trxref|status|transaction_id|tx_ref|plan|gateway)=[^&;]*"
            + "|mkmas_payment=callback");

    CheckoutRoutes(boolean play) { this.play = play; }

    String home() {
        return "https://mkmovies.com.ng/?source=" + (play ? "android_app" : "android_direct");
    }

    String client(String version) {
        return (play ? "MKMoviesAndroid/" : "MKMoviesDirectAndroid/") + version;
    }

    String command(String url) { return play ? AppRoute.command(url) : null; }

    boolean webPage(String url) {
        return play ? AppRoute.webPage(url) : AppRoute.site(url);
    }

    boolean blockedResource(String url) {
        // The normal website checkout needs its HTTPS provider script and iframe.
        return play && AppRoute.alternative(url);
    }

    String launch(String url) {
        if (!play && AppRoute.site(url)) {
            URI u = AppRoute.parse(url);
            String path = u.normalize().getPath();
            String query = u.getRawQuery();
            // An incoming intent may display the plan list or return from checkout;
            // it must not start a payment or run an admin action.
            boolean subscribe = "/subscribe".equals(path) || "/subscribe/".equals(path);
            if (subscribe || "/".equals(path) || "/account/".equals(path) || "/payment-callback/".equals(path)) {
                if (query != null && RETURN.matcher(query).find()) {
                    for (String pair : query.split("&")) {
                        if (!RETURN_FIELD.matcher(pair).matches()) return AppRoute.ACCOUNT;
                    }
                    return url;
                }
                if (subscribe) return "https://mkmovies.com.ng/subscribe/";
            }
        }
        return AppRoute.launch(url);
    }

    // A payment provider must never receive the movie WebView's JS interface or cookies.
    boolean openOutside(String from, String to, boolean gesture, boolean redirect) {
        if (play || !AppRoute.site(from) || AppRoute.site(to)) return false;
        URI target = AppRoute.parse(to);
        if (target == null) return false;
        if (gesture) return true;
        URI origin = AppRoute.parse(from);
        String path = origin.normalize().getPath().toLowerCase(Locale.US);
        boolean checkout = path.equals("/subscribe/") || path.equals("/subscribe") || AppRoute.alternative(from);
        String host = target.getHost().toLowerCase(Locale.US);
        boolean provider = host.equals("wa.me") || host.equals("api.whatsapp.com")
                || host.equals("checkout.paystack.com") || host.equals("checkout.flutterwave.com")
                || host.equals("flutterwave.com") || host.equals("paystack.com");
        return (checkout && (redirect || provider)) || (redirect && provider);
    }
}
