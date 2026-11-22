package com.example.fakewhatsapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PerfilDao {
    @Insert
    void insert(Perfil perfil);

    @Update
    void update(Perfil perfil);

    @Query("SELECT * FROM perfiles WHERE id = :id")
    Perfil findById(String id);

    @Query("SELECT * FROM perfiles WHERE correo = :correo LIMIT 1")
    Perfil findByCorreo(String correo);

    @Query("SELECT COUNT(*) FROM perfiles")
    int contar();

    @Query("SELECT * FROM perfiles WHERE id != :yo AND ("
            + ":q = '' OR IFNULL(nombre, '') LIKE '%' || :q || '%' OR correo LIKE '%' || :q || '%') "
            + "ORDER BY CASE WHEN nombre IS NULL OR nombre = '' THEN correo ELSE nombre END COLLATE NOCASE")
    List<Perfil> buscar(String yo, String q);

    @Query("UPDATE perfiles SET codigo_recuperacion = :hash, codigo_expira = :expira WHERE id = :id")
    void guardarCodigo(String id, String hash, long expira);

    @Query("UPDATE perfiles SET contrasena_hash = :hash, codigo_recuperacion = NULL, codigo_expira = 0 WHERE id = :id")
    void actualizarContrasena(String id, String hash);

    @Query("UPDATE perfiles SET ultima_conexion = :cuando WHERE id = :id")
    void setUltimaConexion(String id, long cuando);

    @Query("UPDATE perfiles SET escribiendo_conversacion_id = :conversacionId WHERE id = :id")
    void setEscribiendo(String id, String conversacionId);

    @Query("SELECT p.* FROM perfiles p "
            + "INNER JOIN conversaciones_miembros m ON m.perfil_id = p.id "
            + "WHERE m.conversacion_id = :conversacionId AND p.id != :yo LIMIT 1")
    Perfil otroDe(String conversacionId, String yo);
}
