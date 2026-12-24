package ng.com.mkmovies.app;
public class RulesTest {
    // Standalone JVM tests. No Android runtime, Google account or credentials required.
    public static void main(String[] args) { run(); }
    static int n;
    static void expect(boolean test){if(!test)throw new AssertionError("Test failure: "+(n+1));n++;}
    public static void run(){
        String site = "https://mkmovies.com.ng";
        CheckoutRoutes direct = new CheckoutRoutes(false);
        CheckoutRoutes play = new CheckoutRoutes(true);
        expect(direct.client("2.11.1").equals("MKMoviesDirectAndroid/2.11.1"));
        expect(play.client("2.11.1").equals("MKMoviesAndroid/2.11.1"));
        expect(direct.home().equals(site+"/?source=android_direct"));
        expect(play.home().equals(site+"/?source=android_app"));
        expect("plans".equals(play.command(site+"/subscribe/")));
        expect(direct.launch(site+"/subscribe/?from=movie").equals(site+"/subscribe/"));
        expect(AppRoute.ACCOUNT.equals(play.launch(site+"/subscribe/")));
        for (String x : new String[]{"/subscribe/", "/subscribe?from=movie", "/?mkmas_payment=start",
                "/?mkmas_payment=bank_transfer", "/?mkvs_checkout=1", "/checkout/", "/redeem-code/",
                "/wp-admin/admin-post.php?action=mkmas_start_paystack", "/bank-transfer/"}) {
            expect(direct.webPage(site+x) && !direct.blockedResource(site+x) && direct.command(site+x)==null);
            expect(!play.webPage(site+x));
        }
        for (String x : new String[]{"/?mkmas_payment=callback&reference=1234",
                "/account/?mkvs_payment=paid&order_id=42&reference=abc",
                "/subscribe/?mkvs_payment=cancelled", "/payment-callback/?mkmas_paystack_callback=1&trxref=xyz"}) {
            expect(direct.launch(site+x).equals(site+x));
            expect(play.launch(site+x).equals(AppRoute.ACCOUNT));
        }
        expect(direct.launch(site+"/?mkvs_payment=paid&mkmas_payment=start").equals(AppRoute.ACCOUNT));
        expect(direct.launch(site+"/?mkmas_payment=start").equals(AppRoute.ACCOUNT));
        expect(direct.launch(site+"/wp-admin/admin-post.php?action=mkmas_start_paystack").equals(AppRoute.ACCOUNT));
        for (String x : new String[]{"http://mkmovies.com.ng/", "javascript:go()", "intent:checkout",
                "https://mkmovies.com.ng@evil.example/", "https://mkmovies.com.ng:7000/subscribe/",
                "https://mkmovies.com.ng\\@evil.example/", "file:///checkout"}) {
            expect(!direct.webPage(x) && direct.launch(x).equals(AppRoute.ACCOUNT));
            expect(!direct.openOutside(site+"/subscribe/",x,true,true));
        }
        for (String x : new String[]{"https://checkout.paystack.com/ref","https://checkout.flutterwave.com/abc",
                "https://wa.me/234?text=confirmation","https://gateway.example/pay"}) {
            expect(!direct.webPage(x) && !play.webPage(x));
            expect(direct.openOutside(site+"/subscribe/",x,true,false));
            expect(direct.openOutside(site+"/subscribe/",x,false,true));
            expect(!play.openOutside(site+"/subscribe/",x,true,true));
            expect(!direct.openOutside("https://unrelated.example/",x,true,true));
        }
        expect(!direct.openOutside(site+"/movies/","https://other.example/",false,false));
        expect(!direct.openOutside(site+"/subscribe/",site+"/checkout/",true,false));
        expect(direct.webPage(site+"/wp-admin/admin-post.php?action=mkmc_download_movie"));
        expect(direct.command(site+"/?mkplay=plans")==null);
        for (String x: new String[]{"/subscribe/","/subscribe?from=film","/?mkplay=plans","/?mkplay=restore","/?mkplay=manage","/?mkmas_payment=start","/redeem-code","/?mkvs_payment=paid","/checkout","/bank-transfer/","/wp-admin/admin-post.php?action=mkmas_start_paystack","/pay%6dent","/payment-callback/"}) expect(!AppRoute.webPage(site+x));
        for (String x:new String[]{"https://mkmovies.com.ng.fake.com/","https://mkmovies.com.ng@elsewhere.com","https://mkmovies.com.ng:4000","http://mkmovies.com.ng/","https://paystack.com/","https://mkmovies.com.ng\\@localhost/","javascript:alert(1)"})expect(!AppRoute.webPage(x) && AppRoute.command(x)==null);
        for (String x: new String[]{"plans","restore","manage"}) expect(x.equals(AppRoute.command(site+"/?mkplay="+x)));
        expect("plans".equals(AppRoute.command(site+"/subscribe/")));
        for(String x:new String[]{"/?source=android_app","/account/","/login/","/wp-admin/admin-ajax.php?action=mkplay_session","/movies/","/wp-admin/admin-post.php?action=mkmc_download_movie","/watch/city-of-dreams/"})expect(AppRoute.webPage(site+x));
        expect(PlanText.label("monthly","P1Y")==null);
        expect(PlanText.label("weekly","P1W").equals("Weekly"));
        expect(PlanText.label("six-months","P6M").equals("Six months"));
        expect(PlanText.label("yearly","P1Y").equals("Yearly"));
        expect(PlanText.describe("P1M",0,"₦1,000",true).equals("₦1,000 every month"));
        expect(PlanText.describe("P1M",3,"₦700",false).equals("₦700 every month for 3 payments"));
        expect(PlanText.describe("P6M",0,"₦5,500",true).equals("₦5,500 every 6 months"));
        expect(PlanText.describe("P7D",1,"Free",false).equals("Free for 7 days"));
        expect(PlanText.describe("P2Q",1,"oops",false)==null);
        long t=1700000000000L;
        expect(!UpdatePolicy.offer(25,24,-1,0,t));
        expect(!UpdatePolicy.offer(25,25,-1,0,t));
        expect(UpdatePolicy.offer(25,26,-1,0,t));
        expect(!UpdatePolicy.offer(25,26,26,t-1,t));
        expect(!UpdatePolicy.offer(25,26,26,t-UpdatePolicy.ONE_DAY+1,t));
        expect(UpdatePolicy.offer(25,26,26,t-UpdatePolicy.ONE_DAY,t));
        expect(UpdatePolicy.offer(25,27,26,t-1000,t));
        expect(UpdatePolicy.offer(25,26,26,t+1,t));
        System.out.println("PASS "+n+" navigation, pricing and Play update tests.");
    }
}
