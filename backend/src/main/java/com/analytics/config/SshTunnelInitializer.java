package com.analytics.config;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.util.Properties;

/**
 * Opens an SSH tunnel BEFORE the Spring DataSource bean is created so that
 * Hikari can immediately connect to {@code jdbc:mysql://localhost:<localPort>}.
 *
 * <p>
 * Enabled only when {@code app.ssh.enabled=true}. The tunnel is closed
 * automatically on JVM shutdown.
 * </p>
 *
 * <p>
 * Authentication: provide either a private-key file (with optional
 * passphrase) or a password. Strict host-key checking is off by default
 * for ease of local dev — set {@code app.ssh.strict-host-key-checking=true}
 * and {@code app.ssh.known-hosts=/path/to/known_hosts} for production.
 * </p>
 */
public class SshTunnelInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(SshTunnelInitializer.class);
    private static volatile Session SESSION;

    @Override
    public void initialize(ConfigurableApplicationContext ctx) {
        Environment env = ctx.getEnvironment();
        if (!Boolean.parseBoolean(env.getProperty("app.ssh.enabled", "false"))) {
            return;
        }
        if (SESSION != null && SESSION.isConnected()) {
            return; // already established (e.g. devtools restart)
        }

        String host = required(env, "app.ssh.host");
        int port = Integer.parseInt(env.getProperty("app.ssh.port", "22"));
        String user = required(env, "app.ssh.user");
        String privateKey = env.getProperty("app.ssh.private-key", "");
        String passphrase = env.getProperty("app.ssh.passphrase", "");
        String password = env.getProperty("app.ssh.password", "");
        int localPort = Integer.parseInt(env.getProperty("app.ssh.local-port", "4000"));
        String remoteHost = required(env, "app.ssh.remote-host");
        int remotePort = Integer.parseInt(env.getProperty("app.ssh.remote-port", "4000"));
        boolean strict = Boolean.parseBoolean(env.getProperty("app.ssh.strict-host-key-checking", "false"));
        String knownHosts = env.getProperty("app.ssh.known-hosts", "");

        try {
            JSch jsch = new JSch();
            if (!knownHosts.isBlank()) {
                jsch.setKnownHosts(knownHosts);
            }
            if (!privateKey.isBlank()) {
                if (!passphrase.isBlank()) {
                    jsch.addIdentity(privateKey, passphrase);
                } else {
                    jsch.addIdentity(privateKey);
                }
            }
            Session session = jsch.getSession(user, host, port);
            if (privateKey.isBlank() && !password.isBlank()) {
                session.setPassword(password);
            }
            Properties cfg = new Properties();
            cfg.put("StrictHostKeyChecking", strict ? "yes" : "no");
            cfg.put("PreferredAuthentications", privateKey.isBlank() ? "password" : "publickey");
            session.setConfig(cfg);
            session.setServerAliveInterval(30_000);
            session.connect(15_000);

            int assigned = session.setPortForwardingL(localPort, remoteHost, remotePort);
            log.info("SSH tunnel established: localhost:{} → {}@{}:{} → {}:{}",
                    assigned, user, host, port, remoteHost, remotePort);

            SESSION = session;
            Runtime.getRuntime().addShutdownHook(new Thread(SshTunnelInitializer::shutdown, "ssh-tunnel-shutdown"));
            ctx.addApplicationListener(event -> {
                if (event instanceof org.springframework.context.event.ContextClosedEvent)
                    shutdown();
            });
        } catch (Exception e) {
            throw new IllegalStateException("Failed to establish SSH tunnel to " + user + "@" + host + ":" + port, e);
        }
    }

    private static void shutdown() {
        Session s = SESSION;
        if (s != null && s.isConnected()) {
            try {
                s.disconnect();
                log.info("SSH tunnel closed.");
            } catch (Exception ignored) {
            }
        }
        SESSION = null;
    }

    private static String required(Environment env, String key) {
        String v = env.getProperty(key);
        if (v == null || v.isBlank())
            throw new IllegalStateException("Missing required property: " + key);
        return v;
    }
}
