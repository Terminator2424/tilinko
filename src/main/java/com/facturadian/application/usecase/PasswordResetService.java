package com.facturadian.application.usecase;

import com.facturadian.application.port.in.PasswordResetUseCase;
import com.facturadian.application.port.in.UserUseCase;
import com.facturadian.application.port.out.EmailSenderPort;
import com.facturadian.application.port.out.PasswordResetTokenRepositoryPort;
import com.facturadian.application.port.out.UserRepositoryPort;
import com.facturadian.domain.exception.BusinessException;
import com.facturadian.domain.model.AppUser;
import com.facturadian.domain.model.PasswordResetToken;
import com.facturadian.domain.model.Role;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class PasswordResetService implements PasswordResetUseCase {

    private static final Logger LOG = Logger.getLogger(PasswordResetService.class.getName());
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAX_PER_EMAIL_PER_HOUR = 3;
    private static final int MAX_PER_CLIENT_PER_HOUR = 10;
    private static final long HOUR_MS = 3_600_000L;

    private final UserRepositoryPort users;
    private final UserUseCase userUseCase;
    private final PasswordResetTokenRepositoryPort tokens;
    private final EmailSenderPort mail;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Deque<Long>> clientRequests = new ConcurrentHashMap<>();
    /** El correo se envía en otro hilo para que la respuesta tarde lo mismo exista o no el correo. */
    private final ExecutorService mailExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread thread = new Thread(r, "mail-sender");
        thread.setDaemon(true);
        return thread;
    });

    public PasswordResetService(UserRepositoryPort users, UserUseCase userUseCase,
                                PasswordResetTokenRepositoryPort tokens, EmailSenderPort mail) {
        this.users = users;
        this.userUseCase = userUseCase;
        this.tokens = tokens;
        this.mail = mail;
    }

    @Override
    public void requestReset(String email, String baseUrl, String clientKey) {
        if (!allowClient(clientKey)) {
            return;
        }
        String address = email == null ? "" : email.trim().toLowerCase();
        if (address.length() > 120 || !EMAIL.matcher(address).matches()) {
            return;
        }
        Optional<AppUser> found = users.findByEmail(address);
        if (found.isEmpty()) {
            return;
        }
        AppUser user = found.get();
        if (user.getRole() == Role.ADMIN) {
            LOG.info("Recuperación por correo omitida: la clave del administrador se cambia en ADMIN_PASSWORD (.env).");
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        tokens.deleteExpiredBefore(now.minusDays(1));
        if (tokens.countCreatedSince(address, now.minusHours(1)) >= MAX_PER_EMAIL_PER_HOUR) {
            return;
        }
        String raw = newToken();
        tokens.invalidateOpenTokens(address, now);
        tokens.save(PasswordResetToken.issue(address, sha256(raw), now));

        String link = baseUrl + "/restablecer?token=" + raw;
        String name = escape(user.getFullName());
        int minutes = PasswordResetToken.VALID_MINUTES;
        String text = "Hola " + user.getFullName() + ",\n\n"
                + "Recibimos una solicitud para restablecer tu contraseña de FacturaDIAN.\n"
                + "Abre este enlace para crear una nueva (vale " + minutes + " minutos y solo se puede usar una vez):\n\n"
                + link + "\n\n"
                + "Si no fuiste tú, ignora este mensaje: tu contraseña no cambia.\n";
        String html = "<div style=\"font-family: 'Courier New', Courier, monospace; max-width: 600px; margin: 0 auto; background-color: #16130f; color: #f4efe4; padding: 40px 20px; border-radius: 8px;\">"
                + "<div style=\"text-align: center; margin-bottom: 30px;\">"
                + "<h1 style=\"color: #e8412c; margin: 0; font-size: 28px; font-family: Georgia, serif;\">Factura<span style=\"color: #f4efe4;\">DIAN</span></h1>"
                + "<p style=\"color: #9a948a; font-size: 12px; margin-top: 5px; letter-spacing: 2px;\">FACTURACIÓN DE VENTA</p>"
                + "</div>"
                + "<div style=\"background-color: #2a251d; padding: 25px; border-radius: 6px; border-left: 4px solid #e8412c;\">"
                + "<p style=\"font-size: 16px; margin-top: 0;\">Hola <b>" + name + "</b>,</p>"
                + "<p style=\"font-size: 14px; line-height: 1.6;\">Recibimos una solicitud para restablecer tu contraseña de FacturaDIAN.</p>"
                + "<div style=\"text-align: center; margin: 30px 0;\">"
                + "<a href=\"" + link + "\" style=\"background-color: #e8412c; color: #ffffff; text-decoration: none; padding: 12px 24px; border-radius: 6px; font-weight: bold; display: inline-block; font-family: sans-serif;\">Crear contraseña nueva</a>"
                + "</div>"
                + "<p style=\"font-size: 12px; color: #9a948a; text-align: center;\">Este enlace vence en " + minutes + " minutos y solo se puede usar una vez.</p>"
                + "</div>"
                + "<p style=\"font-size: 12px; color: #9a948a; text-align: center; margin-top: 30px;\">Si no fuiste tú, ignora este mensaje. Tu contraseña no cambiará.</p>"
                + "</div>";
        sendAsync(new EmailSenderPort.Message(address, "Restablece tu contraseña de FacturaDIAN", text, html));
    }

    @Override
    public boolean isTokenValid(String rawToken) {
        return findUsable(rawToken).isPresent();
    }

    @Override
    public void resetPassword(String rawToken, String newPassword, String confirm) {
        PasswordResetToken token = findUsable(rawToken)
                .orElseThrow(() -> new BusinessException("El enlace no es válido o ya venció. Solicita uno nuevo."));
        // Si la clave no cumple la política, lanza BusinessException y el enlace sigue vigente.
        userUseCase.changePasswordByEmail(token.getEmail(), newPassword, confirm);
        LocalDateTime now = LocalDateTime.now();
        token.markUsed(now);
        tokens.save(token);
        tokens.invalidateOpenTokens(token.getEmail(), now);
        sendAsync(new EmailSenderPort.Message(token.getEmail(), "Tu contraseña de FacturaDIAN fue cambiada",
                "Tu contraseña de FacturaDIAN se acaba de cambiar. Si no fuiste tú, avisa al administrador de inmediato.\n",
                "<p>Tu contraseña de FacturaDIAN se acaba de cambiar.</p>"
                        + "<p>Si no fuiste tú, avisa al administrador de inmediato.</p>"));
    }

    private Optional<PasswordResetToken> findUsable(String rawToken) {
        if (rawToken == null || rawToken.length() < 20 || rawToken.length() > 100) {
            return Optional.empty();
        }
        LocalDateTime now = LocalDateTime.now();
        return tokens.findByTokenHash(sha256(rawToken)).filter(t -> t.isUsable(now));
    }

    private void sendAsync(EmailSenderPort.Message message) {
        mailExecutor.submit(() -> {
            try {
                mail.send(message);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "No se pudo enviar el correo de recuperación", e);
            }
        });
    }

    private boolean allowClient(String key) {
        if (key == null || key.isBlank()) {
            return true;
        }
        long now = System.currentTimeMillis();
        Deque<Long> times = clientRequests.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > HOUR_MS) {
                times.pollFirst();
            }
            if (times.size() >= MAX_PER_CLIENT_PER_HOUR) {
                return false;
            }
            times.addLast(now);
            return true;
        }
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}