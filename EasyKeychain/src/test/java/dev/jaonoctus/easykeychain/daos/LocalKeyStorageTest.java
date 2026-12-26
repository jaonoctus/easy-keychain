package dev.jaonoctus.easykeychain.daos;


import java.util.Arrays;

import dev.jaonoctus.easykeychain.KeychainTestRunner;
import dev.jaonoctus.easykeychain.support.OpenFiles;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;


@RunWith(KeychainTestRunner.class)
public class LocalKeyStorageTest {
    private static final long KEY_ID = 0x1234567890abcdefL;

    private final LocalPublicKeyStorage publicKeys =
            LocalPublicKeyStorage.getInstance(RuntimeEnvironment.getApplication());
    private final LocalSecretKeyStorage secretKeys =
            LocalSecretKeyStorage.getInstance(RuntimeEnvironment.getApplication());

    @Test
    public void readPublicKey__returnsWhatWasWritten() throws Exception {
        byte[] data = keyData();
        publicKeys.writePublicKey(KEY_ID, data);

        Assert.assertArrayEquals(data, publicKeys.readPublicKey(KEY_ID));
    }

    @Test
    public void readSecretKey__returnsWhatWasWritten() throws Exception {
        byte[] data = keyData();
        secretKeys.writeSecretKey(KEY_ID, data);

        Assert.assertArrayEquals(data, secretKeys.readSecretKey(KEY_ID));
    }

    @Test
    public void readPublicKey__missingKeyIsNull() throws Exception {
        Assert.assertNull(publicKeys.readPublicKey(KEY_ID));
    }

    @Test
    public void readSecretKey__missingKeyIsNull() throws Exception {
        Assert.assertNull(secretKeys.readSecretKey(KEY_ID));
    }

    @Test
    public void readPublicKey__closesTheFile() throws Exception {
        publicKeys.writePublicKey(KEY_ID, keyData());

        OpenFiles.assertNoneLeftOpenBy(() -> publicKeys.readPublicKey(KEY_ID));
    }

    @Test
    public void readSecretKey__closesTheFile() throws Exception {
        secretKeys.writeSecretKey(KEY_ID, keyData());

        OpenFiles.assertNoneLeftOpenBy(() -> secretKeys.readSecretKey(KEY_ID));
    }

    private static byte[] keyData() {
        // not a multiple of the read buffer
        byte[] data = new byte[1000];
        Arrays.fill(data, (byte) 0x5a);
        return data;
    }
}
