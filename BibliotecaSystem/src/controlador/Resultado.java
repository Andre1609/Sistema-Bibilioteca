package controlador;

public record Resultado<T>(boolean exitoso, String mensaje, T dato) {

    public static <T> Resultado<T> exito(String mensaje, T dato) {
        return new Resultado<>(true, mensaje, dato);
    }

    public static <T> Resultado<T> error(String mensaje) {
        return new Resultado<>(false, mensaje, null);
    }
}
