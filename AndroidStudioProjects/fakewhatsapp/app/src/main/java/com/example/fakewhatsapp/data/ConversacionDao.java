package com.example.fakewhatsapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;
import java.util.UUID;

@Dao
public abstract class ConversacionDao {
    @Insert
    public abstract void insert(Conversacion conversacion);

    @Insert
    public abstract void insertMiembro(ConversacionMiembro miembro);

    @Query("UPDATE conversaciones SET actualizado_en = :cuando WHERE id = :id")
    public abstract void tocar(String id, long cuando);

    @Query("DELETE FROM conversaciones WHERE id = :id")
    public abstract void eliminar(String id);

    @Query("SELECT c.id FROM conversaciones c "
            + "INNER JOIN conversaciones_miembros a ON a.conversacion_id = c.id AND a.perfil_id = :a "
            + "INNER JOIN conversaciones_miembros b ON b.conversacion_id = c.id AND b.perfil_id = :b "
            + "WHERE c.tipo = 'individual' LIMIT 1")
    public abstract String buscarIndividual(String a, String b);

    @Query("SELECT c.id AS conversacionId, p.id AS otroPerfilId, "
            + "CASE WHEN p.nombre IS NULL OR p.nombre = '' THEN p.correo ELSE p.nombre END AS titulo, "
            + "p.foto_uri AS fotoUri, p.estado AS estado, p.ultima_conexion AS ultimaConexion, "
            + "(SELECT m.contenido FROM mensajes m WHERE m.conversacion_id = c.id "
            + "ORDER BY m.enviado_en DESC LIMIT 1) AS ultimoMensaje, "
            + "COALESCE((SELECT m.enviado_en FROM mensajes m WHERE m.conversacion_id = c.id "
            + "ORDER BY m.enviado_en DESC LIMIT 1), c.actualizado_en) AS hora, "
            + "(SELECT COUNT(*) FROM mensajes m WHERE m.conversacion_id = c.id "
            + "AND m.emisor_id != :yo AND m.estado != 'leido' AND m.eliminado = 0) AS noLeidos "
            + "FROM conversaciones c "
            + "INNER JOIN conversaciones_miembros my ON my.conversacion_id = c.id AND my.perfil_id = :yo "
            + "INNER JOIN conversaciones_miembros ot ON ot.conversacion_id = c.id AND ot.perfil_id != :yo "
            + "INNER JOIN perfiles p ON p.id = ot.perfil_id "
            + "WHERE (:q = '' OR IFNULL(p.nombre, '') LIKE '%' || :q || '%' OR p.correo LIKE '%' || :q || '%') "
            + "ORDER BY hora DESC")
    public abstract List<ConversacionResumen> listar(String yo, String q);

    @Transaction
    public String crearIndividual(String yo, String otro) {
        long ahora = System.currentTimeMillis();
        Conversacion conversacion = new Conversacion();
        conversacion.id = UUID.randomUUID().toString();
        conversacion.tipo = "individual";
        conversacion.creadoEn = ahora;
        conversacion.actualizadoEn = ahora;
        insert(conversacion);

        ConversacionMiembro mio = new ConversacionMiembro();
        mio.id = UUID.randomUUID().toString();
        mio.conversacionId = conversacion.id;
        mio.perfilId = yo;
        mio.rol = "miembro";
        mio.unidoEn = ahora;
        insertMiembro(mio);

        ConversacionMiembro suyo = new ConversacionMiembro();
        suyo.id = UUID.randomUUID().toString();
        suyo.conversacionId = conversacion.id;
        suyo.perfilId = otro;
        suyo.rol = "miembro";
        suyo.unidoEn = ahora;
        insertMiembro(suyo);
        return conversacion.id;
    }
}
