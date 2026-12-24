package ng.com.mkmovies.app;
public class RulesTest {
    // Standalone JVM tests. No Android runtime, Google account or credentials required.
    public static void main(String[] args) { run(); }
    static int n;
    static void expect(boolean test){if(!test)throw new AssertionError("Test failure: "+(n+1));n++;}
    public static void run(){
        String site = "https://mkmovies.com.ng";
        String support = site + "/?mk_support=whatsapp";
        expect(AppRoute.supportTap(site+"/movies/",support,true,false));
        expect(!AppRoute.supportTap(site+"/movies/",support,false,false));
        expect(!AppRoute.supportTap(site+"/movies/",support,true,true));
        expect(!AppRoute.supportTap("https://example.org/",support,true,false));
        expect(!AppRoute.webPage(support) && AppRoute.ACCOUNT.equals(AppRoute.launch(support)));
        for (String url:new String[]{support+"&text=hello", support+"&phone=123", support+"#x",
                "https://wa.me/2349037594372", "https://api.whatsapp.com/send?phone=2349037594372"}) {
            expect(!AppRoute.supportTap(site+"/",url,true,false));
        }
        expect(AppRoute.alternative("https://wa.me/2349037594372?text=receipt"));
        expect("2349037594372".equals(AppRoute.supportNumber("\"2349037594372\"")));
        expect("447700900123".equals(AppRoute.supportNumber("\"447700900123\"")));
        for (String wrong:new String[]{null, "null", "\"123\"", "\"08031112233\"", "\"1234567890123456\"",
                "\"+2349037594372\"", "\"2349037594372&text=hi\"", "\"https://wa.me/1234567890\"", "2349037594372"}) {
            expect(AppRoute.supportNumber(wrong)==null);
        }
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
