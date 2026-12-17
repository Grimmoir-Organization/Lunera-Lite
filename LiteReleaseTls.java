package org.grimmoir.lunera.core.updater;

import java.io.InputStream;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/** Older Android images lack the root for GitHub release assets.
 * Use public Sectigo and ISRG roots from the distribution CA bundle for these
 * connections only. Keep the platform hostname verifier and APK signature checks.
 */
public final class LiteReleaseTls {
    private static volatile SSLSocketFactory legacy;

    private static synchronized SSLSocketFactory sockets(InputStream roots) throws Exception {
        if (legacy == null) {
            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            int index = 0;
            for (Certificate cert : CertificateFactory.getInstance("X.509").generateCertificates(roots)) {
                store.setCertificateEntry("release-" + index++, cert);
            }
            if (index != 4) throw new java.security.cert.CertificateException("Incomplete release roots");
            TrustManagerFactory managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            managers.init(store);
            SSLContext tls = SSLContext.getInstance("TLS");
            tls.init(null, managers.getTrustManagers(), null);
            legacy = tls.getSocketFactory();
        }
        return legacy;
    }

    public static HttpsURLConnection open(URL url, InputStream roots) throws Exception {
        String host = url.getHost();
        if (!"https".equals(url.getProtocol()) || url.getUserInfo() != null ||
                !(host.equals("api.github.com") || host.equals("github.com") ||
                  host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com"))) {
            throw new java.io.IOException("Unexpected release host");
        }
        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
        if (roots != null) connection.setSSLSocketFactory(sockets(roots));
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        return connection;
    }
}
