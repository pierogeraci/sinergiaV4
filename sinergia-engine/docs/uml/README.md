UML diagrams for zoon-engine

What is included
- High-level architecture (hexagonal) diagram: zoon-engine-architecture.puml
- Detailed class diagram for a core service: zoon-content-service.puml

How to view/render
1) Using IntelliJ IDEA + PlantUML plugin
   - Install the "PlantUML Integration" plugin.
   - Open the .puml files; the preview pane should render automatically.

2) Using PlantUML CLI (requires Java)
   - Download plantuml.jar from https://plantuml.com/download
   - From the project root (Windows PowerShell):
     - java -jar .\plantuml.jar .\docs\uml\zoon-engine-architecture.puml
     - java -jar .\plantuml.jar .\docs\uml\zoon-content-service.puml
   - PNG/SVG images will be generated next to the .puml files.

3) Using Docker
   - docker run --rm -v %cd%:/work plantuml/plantuml -tsvg /work/docs/uml/zoon-engine-architecture.puml
   - docker run --rm -v %cd%:/work plantuml/plantuml -tsvg /work/docs/uml/zoon-content-service.puml

Notes and assumptions
- The high-level diagram captures the Clean/Hexagonal layering observed in the codebase: application input ports (interfaces), domain services (implementations), infrastructure adapters (persistence, REST, external systems), and external dependencies (MongoDB, Keycloak, KIE Server).
- The detailed class diagram is derived from ZoonContentService, focusing on its collaborators and main public methods. Helper methods are shown as elided for brevity.
- If you need additional diagrams (sequence diagrams for key flows like create/update content, policy evaluation, etc.), add new .puml files under this folder and follow the same rendering steps.
