package dev.jaonoctus.easykeychain.support;


import java.io.File;

import org.junit.Assert;
import org.junit.Assume;


/** Checks that code closes the files it opens. */
public class OpenFiles {
    private static final int RUNS = 200;

    public interface Action {
        void run() throws Exception;
    }

    public static void assertNoneLeftOpenBy(Action action) throws Exception {
        // the first run may load classes and open files that stay open
        action.run();

        int before = count();
        for (int i = 0; i < RUNS; i++) {
            action.run();
        }
        int leaked = count() - before;

        // other threads may open a few files in the meantime
        Assert.assertTrue(leaked + " files left open after " + RUNS + " runs", leaked < RUNS / 4);
    }

    private static int count() {
        String[] descriptors = new File("/dev/fd").list();
        Assume.assumeNotNull((Object) descriptors);
        return descriptors.length;
    }
}
