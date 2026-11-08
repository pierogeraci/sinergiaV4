import sinergiaWordmark from './assets/sinergia-wordmark.svg';
import './_current.css';

const noop = () => undefined;

function Icon({name, className = ''}: {name: string; className?: string}) {
  return <span className={`material-icons ${className}`} aria-hidden="true">{name}</span>;
}

export function Current() {
  return (
    <div className="sinergia-admin-home">
      <header className="zs-bg-white zs-text-color--carbongray zs-font-size--16 lh-sm border-bottom d-flex justify-content-between p-0">
        <div className="h-100 d-flex align-items-center">
          <div className="zs-height--48 px-2 d-flex align-items-center">
            <button type="button" className="sinergia-admin-home__menu zs-text-color--carbongray" aria-label="Menu" onClick={noop}>
              <Icon name="apps" />
            </button>
          </div>
          <div className="my-auto">
            <button type="button" className="sinergia-admin-home__logo-button" aria-label="Home Page" onClick={noop}>
              <img
                src={sinergiaWordmark}
                className="img-fluid zs-height-max--40 zs-cursor--pointer zs-img-rendering-contrast"
                alt="Sinergia"
              />
            </button>
          </div>
        </div>

        <div className="h-100 mx-auto" />

        <div className="col d-flex justify-content-end">
          <div className="d-flex flex-column mx-2">
            <button type="button" className="sinergia-admin-home__profile zs-bg-darkblue" aria-label="Profilo" onClick={noop}>
              <span className="zs-font-size--18 text-uppercase">?</span>
            </button>
          </div>
        </div>
      </header>

      <main className="sinergia-admin-home__body">
        <div className="container-fluid p-3 mx-2 zs-bg-whitesmoke position-relative">
          <div className="row mt-4">
            <div className="col-lg-12">
              <div className="row">
                <div className="col-12 d-flex justify-content-center p-0 my-5">
                  <div className="zs-bg-white rounded-3 mb-3 d-flex justify-content-end align-items-center px-5 py-3">
                    <h1 className="zs-font-condesed zs-font-size--32 zs-text-color--darkblue text-uppercase mb-0">
                      Pannello di Amministrazione
                    </h1>
                  </div>
                </div>

                <div className="col-12">
                  <div className="zs-bg-white rounded-3 p-4 mx-2">
                    <p className="zs-font-size--16 mb-4 zs-text-color--carbongray">
                      Accedi rapidamente alle principali funzionalità di configurazione dell'applicativo.
                    </p>

                    <div className="row g-3">
                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 bg-white text-start d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer" onClick={noop}>
                          <Icon name="admin_panel_settings" className="zs-text-color--carbongray zs-font-size--24" />
                          <div>
                            <div className="zs-font-weight--700">Definizione ruoli applicativi</div>
                          </div>
                        </button>
                      </div>

                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 bg-white text-start d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer" onClick={noop}>
                          <Icon name="manage_accounts" className="zs-text-color--carbongray zs-font-size--24" />
                          <div>
                            <div className="zs-font-weight--700">Gestione utenti</div>
                          </div>
                        </button>
                      </div>

                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer text-start" onClick={noop}>
                          <div className="d-flex align-items-center justify-content-center">
                            <Icon name="view_agenda" className="zs-text-color--carbongray zs-font-size--24" />
                          </div>
                          <div>
                            <div className="zs-font-weight--700">Gestione entità</div>
                            <small className="zs-text-color--carbongray d-block">
                              Crea e modifica le entità gestite dal sistema e definisci tutti gli elementi associati a ciascuna entità.
                            </small>
                          </div>
                        </button>
                      </div>

                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer text-start" onClick={noop}>
                          <div className="d-flex align-items-center justify-content-center">
                            <Icon name="schema" className="zs-text-color--carbongray zs-font-size--24" />
                          </div>
                          <div>
                            <div className="zs-font-weight--700">Gestione organigramma</div>
                            <small className="zs-text-color--carbongray d-block">
                              Organizza la struttura gerarchica del sistema definendo gruppi, ruoli e profili applicativi per modellare correttamente i permessi degli utenti.
                            </small>
                          </div>
                        </button>
                      </div>

                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer text-start" onClick={noop}>
                          <div className="d-flex align-items-center justify-content-center">
                            <Icon name="rule" className="zs-text-color--carbongray zs-font-size--24" />
                          </div>
                          <div>
                            <div className="zs-font-weight--700">Gestione regole</div>
                            <small className="zs-text-color--carbongray d-block">
                              Crea regole per gestire comportamenti personalizzati, automatizzare processi e collegarle alle entità del sistema.
                            </small>
                          </div>
                        </button>
                      </div>

                      <div className="col-md-4 col-12">
                        <button type="button" className="border rounded-3 p-3 h-100 w-100 d-flex align-items-start gap-3 zs-hover-card zs-cursor--pointer text-start" onClick={noop}>
                          <div className="d-flex align-items-center justify-content-center">
                            <Icon name="account_tree" className="zs-text-color--carbongray zs-font-size--24" />
                          </div>
                          <div>
                            <div className="zs-font-weight--700">Gestione workflow</div>
                            <small className="zs-text-color--carbongray d-block">
                              Crea e modifica graficamente i processi BPMN e gestisci le bozze e le versioni pubblicate.
                            </small>
                          </div>
                        </button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>

      <footer className="sinergia-admin-home__footer zs-bg-darkblue zs-text-color--white">
        <div className="d-flex flex-row">
          <div className="p-2 zs-font-weight--500 p-3" />
          <div className="p-2 zs-font-weight--500 p-3" />
        </div>
      </footer>
    </div>
  );
}
