---
name: Sync entità fallisce su riferimenti a versioni ritirate
description: Perché un'impostazione salvata in Admin non arriva al Client (evento SinergiaEntityUpdated in ERROR).
---

La sincronizzazione Mongo→PostgreSQL risolve il nome dei target weakreference tramite id. `findById` filtra `endDate=null`: se una property (anche non modificata) punta a una versione ritirata di un'altra entità, l'evento va in ERROR ("SinergiaEntity not found with id") e il Client non vede nessuna modifica dell'entità. Il listener e lo startup runner usano ora `findByIdNotDeleted`.

**Why:** salvare `createAction` su `director` non aveva effetto nel Client perché `paClient` puntava a `pae` v44 ritirata.

**How to apply:** se un salvataggio Admin "non arriva" al Client, controllare in `master.Events` gli eventi `status:"ERROR"` e confrontare `flg_agi_azn` in `sinergia_entity.cfz_frm_dto_tab`.
