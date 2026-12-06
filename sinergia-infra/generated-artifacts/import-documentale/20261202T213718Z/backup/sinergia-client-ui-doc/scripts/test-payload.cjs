// Run the real payload/action methods without bootstrapping the Angular app.
// This covers their logic, not rendering or authenticated HTTP integration.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const ts = require('typescript');
const core = require('jasmine-core');
const {cloneDeep, keyBy, noop} = require('lodash');
const root = path.resolve(__dirname, '..');
const base = 'src/app/modules/';
const servicePath = base + 'sinergia-common/services/sinergia-form-validation.service.ts';
const widgetPath = base + 'sinergia-client/components/sinergia-widget-item/sinergia-widget-item.component.ts';

function parse(file) {
  return ts.createSourceFile(file, fs.readFileSync(path.join(root, file), 'utf8'),
    ts.ScriptTarget.Latest, true);
}
function methodClass(file, className, methodName) {
  const source = parse(file);
  const owner = source.statements.find(node => ts.isClassDeclaration(node) && node.name.text === className);
  const method = owner.members.find(node => ts.isMethodDeclaration(node) && node.name.getText(source) === methodName);
  return `class ${className} { ${method.getText(source)} }`;
}
const jasmine = core.core(core);
const env = jasmine.getEnv();
env.configure({random: false});
const context = vm.createContext({
  ...core.interface(jasmine, env), cloneDeep, keyBy, noop, console,
  MatSelectChange: class MatSelectChange {},
  setTimeout, clearTimeout
});
function run(source) {
  vm.runInContext(ts.transpileModule(source, {
    compilerOptions: {target: ts.ScriptTarget.ES2020}
  }).outputText, context);
}
run(methodClass(servicePath, 'SinergiaFormValidationService', 'processPayloadData'));
run(methodClass(widgetPath, 'SinergiaWidgetItemComponent', 'executeAction'));
const spec = parse(servicePath.replace('.ts', '.spec.ts'));
run(spec.statements.filter(node => !ts.isImportDeclaration(node))
  .map(node => node.getText(spec)).join('\n'));
let passed = 0;
env.addReporter({
  specDone(result) {
    if (result.status === 'passed') passed++;
    for (const failure of result.failedExpectations) {
      console.error(result.fullName + '\n' + failure.message);
    }
  },
  jasmineDone(result) {
    console.log(`Payload/action regression tests: ${passed} passed; ${result.overallStatus}`);
    for (const failure of result.failedExpectations || []) console.error(failure.message);
    process.exitCode = result.overallStatus === 'passed' ? 0 : 1;
  }
});
env.execute();
