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

    // Mensajes para aprobación de cuenta
    public static String getApprovalMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
               "Nos complace informarte que tu solicitud de registro en la plataforma del Municipio ha sido aprobada.\n\n" +
               "Ahora puedes iniciar sesión con tus credenciales y acceder a todos los servicios disponibles.\n\n" +
               "Si tienes alguna dificultad para acceder, por favor contáctanos.\n\n" +
               "Atentamente,\nEl equipo del Municipio";
    }

    // Mensajes para rechazo de cuenta
    public static String getRejectionMessage(String userName) {
        return "Hola " + userName + ",\n\n" +
               "Lamentamos informarte que tu solicitud de registro en la plataforma del Municipio no ha sido aprobada.\n\n" +
               "Si crees que esto es un error o deseas más información, por favor contáctanos directamente en nuestras oficinas.\n\n" +
               "Atentamente,\nEl equipo del Municipio";
    }


   
}