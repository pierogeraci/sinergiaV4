import importlib.util
import json
import os
from pathlib import Path
import stat
import subprocess
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("check_folders", Path(__file__).with_name("check-folders.py"))
diagnostic = importlib.util.module_from_spec(spec)
spec.loader.exec_module(diagnostic)


class FolderDiagnosticTests(unittest.TestCase):
    def test_sql_is_explicitly_read_only(self):
        self.assertIn("BEGIN TRANSACTION READ ONLY", diagnostic.SQL)
        self.assertIn("sinergia_entity.ana_ent_tab", diagnostic.SQL)
        self.assertNotIn("UPDATE ", diagnostic.SQL)
        self.assertNotIn("DELETE ", diagnostic.SQL)

    def test_comparison_distinguishes_instances_from_definitions(self):
        mongo = [{"database": "test", "entities": [{
            "entityName": "folder", "total": 13, "active": 12,
            "definitions": [{"id": "new", "current": True}, {"id": "old", "current": False}]
        }]}]
        report = diagnostic.compare(mongo, [{"entityName": "folder", "definitionId": "old"}])
        self.assertEqual(13, report[0]["mongoInstances"])
        self.assertEqual(1, report[0]["sqlDefinitionRows"])
        self.assertFalse(report[0]["sqlMatchingCurrentDefinition"])
        self.assertTrue(diagnostic.compare(mongo, [
            {"entityName": "folder", "definitionId": "new"}])[0]["sqlMatchingCurrentDefinition"])

    def test_report_is_private_and_never_overwrites(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "report.json"
            diagnostic.private_report(path, {"value": 3})
            self.assertEqual(0o600, stat.S_IMODE(path.stat().st_mode))
            self.assertEqual({"value": 3}, json.loads(path.read_text()))
            with self.assertRaises(FileExistsError):
                diagnostic.private_report(path, {"value": 9})

    def test_command_error_does_not_disclose_stderr(self):
        with patch.object(subprocess, "run", return_value=subprocess.CompletedProcess(
                ["node"], 1, "", "mongodb://user:SECRET@host")):
            with self.assertRaisesRegex(RuntimeError, "dettagli riservati omessi") as error:
                diagnostic.run(["node"])
        self.assertNotIn("SECRET", str(error.exception))

    def test_mongo_program_parses(self):
        result = subprocess.run(["node", "--check"], input=diagnostic.MONGO_JS,
                                capture_output=True, text=True)
        self.assertEqual(0, result.returncode, result.stderr)

    def test_mongo_driver_fixture(self):
        """Esegue il programma Node completo senza DB, simulando il driver in sola lettura."""
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            module = root / "node_modules/mongodb"
            module.mkdir(parents=True)
            (root / "package.json").write_text("{}")
            (module / "index.js").write_text(r"""
class ObjectId {constructor(v){this.v=v;} toString(){return this.v;}}
const parent = new ObjectId('p1');
const models = [{_id:new ObjectId('def'),entityName:'folder',sinergiaFolder:true,
 latestVersion:true,status:'PUBLISHED'},
 {_id:new ObjectId('old'),entityName:'oldFolder',sinergiaFolder:true,
 latestVersion:false,endDate:'2020-01-01'}];
const docs = [{_id:new ObjectId('f1'),data:{title:'Cartella'},sinergiaParentId:parent,
 sinergiaAncestors:[parent]}];
const cols = ['SinergiaEntityModel','folderInstances','oldFolderInstances'];
class MongoClient {
 async connect() {}
 async close() {}
 db(name) {return {
  listCollections:()=>({toArray:async()=>cols.map(name=>({name}))}),
  collection:col=>({
   find:()=>col==='SinergiaEntityModel'?{toArray:async()=>models}:{
    async *[Symbol.asyncIterator](){if(col==='folderInstances')yield* docs;},async close(){}},
   countDocuments:async q=>col==='oldFolderInstances'?0:q.sinergiaParentId===null?0:1,
   aggregate:()=>({toArray:async()=>col==='folderInstances'?[{_id:parent,count:1}]:[]}),
   findOne:async()=>null
  })
 };}
}
module.exports={MongoClient,ObjectId};
""")
            output = diagnostic.run(["node", "-e", diagnostic.MONGO_JS], data=json.dumps({
                "modules": str(root), "uri": "fixture", "databases": ["test"],
                "tenant": "test", "entities": [], "limit": 5}))
            report = json.loads(output)[0]
            self.assertTrue(report["expectedTenant"])
            folder = next(e for e in report["entities"] if e["entityName"] == "folder")
            self.assertEqual(1, folder["total"])
            self.assertEqual("missing_parent", folder["parentGroups"][0]["state"])
            self.assertEqual("Cartella", folder["samples"][0]["title"])
            self.assertEqual(0, folder["hierarchyIssues"]["lastAncestorMismatch"])
            old = next(e for e in report["entities"] if e["entityName"] == "oldFolder")
            self.assertFalse(old["currentFolder"])


if __name__ == "__main__":
    unittest.main()
