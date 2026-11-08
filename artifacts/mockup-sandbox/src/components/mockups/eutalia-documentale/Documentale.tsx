// Mock-up completo del Documentale Eutalia, mantenuto come riferimento di lavoro.
export function Documentale() {
  return <iframe title="Documentale Eutalia" src={`${import.meta.env.BASE_URL}eutalia/documentale.html`}
    style={{ border: 0, width: "100vw", height: "100vh", display: "block" }} />;
}
export default Documentale;
