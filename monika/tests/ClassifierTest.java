import org.telegram.monika.Classifier;

/** Chạy bằng scripts/run-tests.sh (javac thuần, không cần Gradle). */
public class ClassifierTest {
    static int failures = 0;

    static void eq(String name, int expected, int actual) {
        if (expected != actual) {
            failures++;
            System.out.println("FAIL " + name + ": expected " + expected + " got " + actual);
        } else {
            System.out.println("ok   " + name);
        }
    }

    public static void main(String[] a) {
        long me = 100;
        eq("tin của mình gửi -> NONE", Classifier.NONE, Classifier.classify(true, true, true, me, true, me));
        eq("tin thường -> NONE", Classifier.NONE, Classifier.classify(false, false, false, 0, false, me));
        eq("tin thường có reply người khác -> NONE", Classifier.NONE, Classifier.classify(false, false, true, 55, false, me));
        eq("@tag, không reply -> MENTION", Classifier.MENTION, Classifier.classify(false, true, false, 0, true, me));
        eq("mentioned không entity, không reply -> MENTION", Classifier.MENTION, Classifier.classify(false, true, false, 0, false, me));
        eq("reply vào tin mình (biết người gửi) -> REPLY", Classifier.REPLY, Classifier.classify(false, false, true, me, false, me));
        eq("reply vào tin mình và có @tag -> REPLY (ưu tiên)", Classifier.REPLY, Classifier.classify(false, true, true, me, true, me));
        eq("server bật mentioned cho reply, không biết người gửi -> REPLY", Classifier.REPLY, Classifier.classify(false, true, true, 0, false, me));
        eq("reply vào người khác nhưng @tag mình -> MENTION", Classifier.MENTION, Classifier.classify(false, true, true, 55, true, me));
        eq("selfId = 0 không được khớp nhầm", Classifier.NONE, Classifier.classify(false, false, true, 0, false, 0));
        System.exit(failures == 0 ? 0 : 1);
    }
}
