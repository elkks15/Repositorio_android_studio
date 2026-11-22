package com.example.fakewhatsapp.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

@Dao
public interface DispositivoDao {
    @Insert
    void insert(Dispositivo dispositivo);

    @Query("SELECT * FROM dispositivos WHERE id = :id")
    Dispositivo findById(String id);

    @Query("UPDATE dispositivos SET token_jwt = :token, ultimo_acceso = :cuando, activo = 1 WHERE id = :id")
    void guardarToken(String id, String token, long cuando);

    @Query("UPDATE dispositivos SET ultimo_acceso = :cuando WHERE id = :id")
    void tocar(String id, long cuando);

    @Query("UPDATE dispositivos SET activo = 0 WHERE id = :id")
    void desactivar(String id);

    @Query("UPDATE dispositivos SET activo = 0 WHERE perfil_id = :perfilId")
    void desactivarTodos(String perfilId);
}
