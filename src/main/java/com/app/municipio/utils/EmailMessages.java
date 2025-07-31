package com.app.municipio.utils;

public class EmailMessages {

    // Mensajes para registro de usuarios
    public static String getRegistrationReceivedMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
               "Gracias por registrarte en la plataforma del Municipio.\n" +
               "Tu solicitud de registro está siendo revisada por nuestro equipo administrativo.\n\n" +
               "Recibirás una notificación por correo electrónico una vez que tu cuenta haya sido aprobada.\n\n" +
               "Si tienes alguna pregunta, no dudes en contactarnos.\n\n" +
               "Atentamente,\nEl equipo del Municipio";
    }

    public static String getRegistrationReceivedSubject() {
        return "Registro en Plataforma Municipal - En revisión";
    }
    public static String getStatusSubject(String status) {
        return "Tu cuenta ha sido " + status.toLowerCase() + " - Plataforma Municipal";
    }

    public static String getRecoveryPasswordSubject() {
        return "Código de Seguridad - Plataforma Municipal";
    }

    public static String getPasswordChangeSubject() {
        return "Actualización de datos - Plataforma Municipal";
    }

    // Mensajes para aprobación de cuenta
    public static String getApprovalMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
                "Nos complace informarte que tu solicitud de registro en la plataforma del Municipio ha sido aprobada.\n\n" +
                "Para completar tu registro, por favor sube el documento adjunto firmado a la plataforma a la brevedad.\n\n" +
                "Una vez recibido y verificado el documento firmado, podrás acceder al registro de tu empresa.\n\n" +
                "Si tienes alguna dificultad para realizar esta acción, por favor contáctanos.\n\n" +
                "Atentamente,\nEl equipo del Municipio";

    }


    // Mensajes para rechazo de cuenta
    public static String getRejectionMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
               "Lamentamos informarte que tu solicitud de registro en la plataforma del Municipio no ha sido aprobada.\n\n" +
               "Si crees que esto es un error o deseas más información, por favor contáctanos directamente en nuestras oficinas.\n\n" +
               "Atentamente,\nEl equipo del Municipio";
    }

    public static String getRecoverOtpMessage(String username, String otp) {
        return """
               Hola %s,
               
               Te compartimos tu codigo de seguridad para tu proceso de recuperacion de claves.
               
               Tu codigo OTP es: %s.
               
               Atentamente,
               
               El equipo del Municipio
               """.formatted(username, otp);
    }
    public static String getChangePasswordMessage(String username ) {
        return """
               Hola %s,
               
              Te comunicamos que tu clave ha sido modificada con éxito.
               
               Atentamente,
               
               El equipo del Municipio
               """.formatted(username);
    }
    // Mensajes para aprobación de Documentos firmados
    public static String getApprovalSignedMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
                "Nos complace informarte que tu documentación ha sido revisada y aprobada por nuestro equipo.\n\n" +
                "Ya puedes acceder a todas las funcionalidades disponibles en la plataforma, incluyendo el registro de tu empresa.\n\n" +
                "Si tienes alguna dificultad o necesitas asistencia, no dudes en contactarnos.\n\n" +
                "Atentamente,\n" +
                "El equipo del Municipio";
    }
    // Mensajes para rechazo de Documentos firmados
    public static String getRejectionSignedMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
                "Lamentamos informarte que tu documentación firmada ha sido rechazada tras el proceso de validación.\n\n" +
                "Esto puede deberse a que el archivo enviado no cumple con los requisitos establecidos o está incompleto.\n\n" +
                "Te invitamos a revisar los documentos y subir nuevamente una versión válida desde tu perfil en la plataforma.\n\n" +
                "Si tienes preguntas o necesitas asistencia, no dudes en contactarnos.\n\n" +
                "Atentamente,\n" +
                "El equipo del Municipio";
    }

}