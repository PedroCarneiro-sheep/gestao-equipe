package com.gestao.equipe.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Envio de email via Brevo SMTP. Quando o SMTP nao esta configurado (dev sem
 * MAIL_USERNAME), apenas loga o conteudo — assim o fluxo de reset funciona
 * localmente sem credenciais.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String from;
    private final String fromName;
    private final boolean configurado;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.email.from:no-reply@gestao-equipe.local}") String from,
                        @Value("${app.email.from-name:Gestao de Equipe}") String fromName,
                        @Value("${spring.mail.username:}") String mailUsername) {
        this.mailSender = mailSender;
        this.from = from;
        this.fromName = fromName;
        this.configurado = mailUsername != null && !mailUsername.isBlank();
    }

    @Async
    public void enviarRedefinicaoSenha(String destinatario, String nome, String linkReset) {
        String assunto = "Redefinicao de senha — Gestao de Equipe";
        String corpo = "Ola " + nome + ",\n\n"
                + "Recebemos um pedido para redefinir sua senha. Use o link abaixo (valido por 1 hora):\n\n"
                + linkReset + "\n\n"
                + "Se voce nao solicitou, ignore este email.\n";
        enviar(destinatario, assunto, corpo);
    }

    private void enviar(String destinatario, String assunto, String corpo) {
        if (!configurado) {
            log.warn("[EMAIL DEV — SMTP nao configurado] Para: {} | Assunto: {}\n{}", destinatario, assunto, corpo);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromName + " <" + from + ">");
            msg.setTo(destinatario);
            msg.setSubject(assunto);
            msg.setText(corpo);
            mailSender.send(msg);
            log.info("Email enviado para {}", destinatario);
        } catch (Exception e) {
            log.error("Falha ao enviar email para {}: {}", destinatario, e.getMessage());
        }
    }
}
