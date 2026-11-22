package com.example.fakewhatsapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MensajeDao {
    @Insert
    void insert(Mensaje mensaje);

    @Query("SELECT * FROM mensajes WHERE conversacion_id = :conversacionId AND eliminado = 0 ORDER BY enviado_en ASC")
    List<Mensaje> listar(String conversacionId);

    @Query("UPDATE mensajes SET estado = :estado WHERE conversacion_id = :conversacionId "
            + "AND emisor_id != :yo AND estado != 'leido'")
    void marcarEstadoRecibidos(String conversacionId, String yo, String estado);

    @Query("UPDATE mensajes SET estado = 'leido' WHERE conversacion_id = :conversacionId AND emisor_id != :yo")
    void marcarLeidos(String conversacionId, String yo);

    @Query("UPDATE mensajes SET estado = :estado WHERE conversacion_id = :conversacionId "
            + "AND emisor_id = :emisor AND estado != 'leido'")
    void marcarEstadoDeEmisor(String conversacionId, String emisor, String estado);

    @Query("UPDATE mensajes SET estado = 'leido' WHERE conversacion_id = :conversacionId AND emisor_id = :emisor")
    void marcarLeidosDeEmisor(String conversacionId, String emisor);

    @Query("UPDATE mensajes SET reaccion = :reaccion WHERE id = :id")
    void setReaccion(String id, String reaccion);

    @Query("UPDATE mensajes SET eliminado = 1, contenido = '', reaccion = '' WHERE id = :id")
    void softDelete(String id);

    @Query("SELECT * FROM mensajes WHERE id = :id LIMIT 1")
    Mensaje findById(String id);
}
