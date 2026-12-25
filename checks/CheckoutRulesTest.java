package ng.com.mkmovies.app;
public class CheckoutRulesTest {
    static int n;
    static void expect(boolean test) { if (!test) throw new AssertionError("Checkout test " + (n + 1)); n++; }
    public static void main(String[] args) {
        String site = "https://mkmovies.com.ng";
        CheckoutRoutes direct = new CheckoutRoutes(false);
        CheckoutRoutes play = new CheckoutRoutes(true);
        for (String path : new String[]{"/subscribe/", "/subscribe?from=movie", "/payment-callback/?status=successful",
                "/?mkmas_payment=start", "/wp-admin/admin-post.php?action=mkmas_start_paystack",
                "/?mkvs_payment=callback", "/account/", "/watch/movie/"}) {
            String url = site + path;
            expect(direct.webPage(url));
            expect(direct.command(url) == null);
            expect(play.webPage(url) == AppRoute.webPage(url));
            expect(play.blockedResource(url) == AppRoute.alternative(url));
        }
        for (String url : new String[]{"https://checkout.flutterwave.com/v3.js",
                "https://checkout.flutterwave.com/v3/hosted/pay/123", "https://js.paystack.co/v1/inline.js",
                "https://checkout.paystack.com/checkout", "https://flutterwave.com/pay/123",
                "https://wa.me/2349037594372"}) {
            expect(!direct.blockedResource(url));
            expect(play.blockedResource(url) == AppRoute.alternative(url));
        }
        for (String url : new String[]{"https://mkmovies.com.ng.evil.example/subscribe/",
                "https://mkmovies.com.ng@evil.example/", "http://mkmovies.com.ng/subscribe/",
                "javascript:alert(1)", "file:///etc/passwd", "https://evil.example/"}) {
            expect(!direct.webPage(url));
            expect(!direct.openOutside(site + "/subscribe/", url, false, false));
        }
        expect(direct.openOutside(site + "/subscribe/", "https://checkout.flutterwave.com/checkout", false, false));
        expect(direct.openOutside(site + "/subscribe/", "https://checkout.paystack.com/checkout", false, true));
        expect(direct.openOutside(site + "/account/", "https://wa.me/2349037594372", true, false));
        expect(!play.openOutside(site + "/subscribe/", "https://checkout.flutterwave.com/checkout", true, true));
        expect(!direct.openOutside("https://evil.example/", "https://checkout.flutterwave.com/checkout", true, true));
        expect(!direct.openOutside(site + "/subscribe/", site + "/account/", true, false));
        expect((site + "/subscribe/").equals(direct.launch(site + "/subscribe/?plan=monthly")));
        String callback = site + "/payment-callback/?mkvs_payment=callback&reference=test123&status=successful";
        expect(callback.equals(direct.launch(callback)));
        expect(AppRoute.ACCOUNT.equals(direct.launch(callback + "&action=mkmas_start_paystack")));
        expect(AppRoute.ACCOUNT.equals(direct.launch(site + "/?mkmas_payment=start")));
        expect((site + "/?source=android_direct").equals(direct.home()));
        expect((site + "/?source=android_app").equals(play.home()));
        expect("MKMoviesDirectAndroid/2.11.3".equals(direct.client("2.11.3")));
        expect("MKMoviesAndroid/2.11.3".equals(play.client("2.11.3")));
        for (String action : new String[]{"plans", "restore", "manage"})
            expect(action.equals(play.command(site + "/?mkplay=" + action)));
        System.out.println("PASS " + n + " checkout routing and retained Play behavior tests.");
    }
}