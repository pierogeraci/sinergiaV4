---
name: MongoDB seed post-reset (client login)
description: Sequenza completa di documenti da creare in MongoDB db=master dopo ogni reset per far funzionare il login della client UI (currentlyUsed endpoint).
---

## Problema
Dopo un reset di Replit, MongoDB è vuoto. `LocalContextHeadersFilter` in zoon-engine legge
da `master` i primi documenti di Group/Role/Profile per costruire gli header di contesto.
`ItemService.getInfo` usa poi quegli header per leggere `UserCollection` e deserializza
`profileList` come `List<ProfileDocument>` (oggetti embedded, NON ObjectId).

## Sequenza corretta (script Mongo shell)

```javascript
MONGO=/nix/store/c3l5axlpfsvn0cj281si9dqvncai0r3n-mongodb-7.0.16/bin/mongo
$MONGO --quiet master --eval '
var now = new Date();
var rolOid  = ObjectId("6a805cc58540b645f1c08b42");  // da ana_rol_tab in Postgres
var pflOid  = ObjectId("6a805ce18540b645f1c08b45");  // da ana_pfl_utn_tab in Postgres
var usrOid  = db.UserCollection.findOne({keycloakId:"local-admin-uuid-001"})._id;

// 1. ZoonApplicationRoleModel
var appROid = new ObjectId();
db.ZoonApplicationRoleModel.insertOne({
  _id: appROid, tenantId: "master",
  roleName: "ADMIN", description: "Ruolo amministratore",
  zoonJobs: [], version: 1, latestVersion: true,
  creationUser: "admin", creationDate: now, modificationUser: "admin", modificationDate: now
});

// 2. GroupCollection
var grpOid = new ObjectId();
db.GroupCollection.insertOne({
  _id: grpOid, tenantId: "master",
  groupName: "DEFAULT_GROUP", label: "Default Group",
  enabled: true, searchable: true,
  containerGroup: null, parentId: null,
  childrenGroups: [], childrenRoles: [],
  creationUser: "admin", creationDate: now
});

// 3. RoleCollection - upsert con tutti i campi obbligatori
// applicationRoleKey e associatedGroupId sono String (non ObjectId)
var appRStr = appROid.toString().replace(/ObjectId\("(.*)"\)/, "$1");
var grpStr  = grpOid.toString().replace(/ObjectId\("(.*)"\)/, "$1");
db.RoleCollection.updateOne({_id: rolOid}, {$set: {
  name: "ADMIN", label: "Amministratore",
  enabled: true, searchable: true,
  applicationRoleKey: appRStr, applicationRoleName: "ADMIN",
  associatedGroupId: grpStr, associatedGroupName: "DEFAULT_GROUP",
  tenantId: "master"
}}, {upsert: true});

// 4. ProfileCollection - upsert con tutti i campi
db.ProfileCollection.updateOne({_id: pflOid}, {$set: {
  name: "Default", label: "Profilo Default",
  roleId: rolOid, userId: usrOid,
  enabled: true, searchable: true, tenantId: "master"
}}, {upsert: true});

// 5. UserCollection - profileList deve contenere oggetti embedded COMPLETI (non ObjectId)
var embeddedProfile = {
  _id: pflOid, name: "Default", label: "Profilo Default",
  roleId: rolOid, userId: usrOid,
  enabled: true, searchable: true, tenantId: "master"
};
db.UserCollection.updateOne({keycloakId:"local-admin-uuid-001"}, {$set: {
  profileList: [embeddedProfile],
  defaultProfile: embeddedProfile,
  roleList: [rolOid],
  searchable: true,          // CRITICO: null causa NPE in ItemService.getInfo
  enabled: true,
  username: "admin", tenantId: "master"
}});
print("Seed completato. HTTP 200 atteso su /clients/users/profiles/currentlyUsed/");
'
```

## Regole critiche
- `profileList` = array di oggetti `ProfileDocument` embedded (con tutti i campi), NON `[ObjectId]`
- `searchable` su `UserCollection` DEVE essere `true` (Boolean): se null → NPE in `ItemService.getInfo`
- `applicationRoleKey` e `associatedGroupId` su `RoleCollection` sono **String** (hex dell'ObjectId), NON ObjectId
- Riavviare `zoon-engine` dopo il seed (il filtro cacheà i defaults al primo request)

## ObjectId persistenti (da Postgres)
- `rolOid = 6a805cc58540b645f1c08b42` → `ana_rol_tab.jcr_uuid`
- `pflOid = 6a805ce18540b645f1c08b45` → `ana_pfl_utn_tab.jcr_uuid`
- `UserCollection` admin: `keycloakId = "local-admin-uuid-001"`
