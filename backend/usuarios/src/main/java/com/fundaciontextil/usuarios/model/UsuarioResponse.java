package com.fundaciontextil.usuarios.model;

public record UsuarioResponse(
        Long id,
        String nombre,
        String correo,
        Rol rol,
        Estado estado,
        String telefono,
        String region,
        String comuna) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.getEstado(),
                usuario.getTelefono(),
                usuario.getRegion(),
                usuario.getComuna());
    }
}
