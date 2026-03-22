import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.awt.Color;
import java.awt.Point;

public class AgenteRobot extends Agent {
    public double x, y;
    public double dx, dy;
    public Color color;
    public Point objetivoAsignado = null;
    public double velocidad = 2.5;
    
    protected void setup() {
        // Inicializar posición aleatoria
        this.x = Math.random() * (SimuladorSMA.WIDTH - 100) + 50;
        this.y = Math.random() * (SimuladorSMA.HEIGHT - 100) + 50;
        double angulo = Math.random() * 2 * Math.PI;
        this.dx = Math.cos(angulo) * velocidad;
        this.dy = Math.sin(angulo) * velocidad;
        this.color = new Color((int)(Math.random()*200+55), (int)(Math.random()*200+55), (int)(Math.random()*200+55));

        // Registrar agente en el Directorio de Servicios (DF) de JADE
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("explorador");
        sd.setName("JADE-Robot");
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) { fe.printStackTrace(); }

        // Añadir a la lista de la GUI
        SimuladorSMA.robots.add(this);

        // Comportamiento 1: Movimiento y Percepción del entorno (Cada 50ms)
        addBehaviour(new TickerBehaviour(this, 50) {
            protected void onTick() {
                moverYPercibir();
            }
        });

        // Comportamiento 2: Escuchar mensajes de coordinación
        addBehaviour(new ReceptorMensajes());
        
        System.out.println("Agente " + getLocalName() + " iniciado.");
    }

    private void moverYPercibir() {
        if (objetivoAsignado == null) {
            // Exploración aleatoria (rebotando en bordes)
            x += dx; y += dy;
            if (x <= 10 || x >= SimuladorSMA.WIDTH - 10) dx *= -1;
            if (y <= 10 || y >= SimuladorSMA.HEIGHT - 30) dy *= -1;

            // Percibir entorno (Visión local)
            synchronized(SimuladorSMA.objetivos) {
                for (Point p : SimuladorSMA.objetivos) {
                    if (Point.distance(x, y, p.x, p.y) < 100) { // Radio de visión
                        objetivoAsignado = p;
                        avisarAOtros(p); // Coordinación: avisa que va a por él
                        break;
                    }
                }
            }
        } else {
            // Dirigirse al objetivo
            double dist = Point.distance(x, y, objetivoAsignado.x, objetivoAsignado.y);
            if (dist < 5) {
                // Objetivo alcanzado
                synchronized(SimuladorSMA.objetivos) {
                    if (SimuladorSMA.objetivos.contains(objetivoAsignado)) {
                        SimuladorSMA.objetivos.remove(objetivoAsignado);
                        SimuladorSMA.objetivosRecolectados++;
                        System.out.println(getLocalName() + " ha recolectado un objetivo.");
                    }
                }
                objetivoAsignado = null; // Volver a explorar
            } else {
                x += ((objetivoAsignado.x - x) / dist) * velocidad;
                y += ((objetivoAsignado.y - y) / dist) * velocidad;
            }
        }
    }

    private void avisarAOtros(Point p) {
        // Busca a otros robots en el DF y les envía un INFORM
        try {
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setType("explorador");
            template.addServices(sd);
            DFAgentDescription[] result = DFService.search(this, template);
            
            ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
            msg.setContent(p.x + "," + p.y);
            for (int i = 0; i < result.length; ++i) {
                if (!result[i].getName().equals(getAID())) {
                    msg.addReceiver(result[i].getName());
                }
            }
            send(msg);
        } catch (FIPAException fe) { fe.printStackTrace(); }
    }

    private class ReceptorMensajes extends CyclicBehaviour {
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
            ACLMessage msg = myAgent.receive(mt);
            if (msg != null) {
                // Otro robot avisa que ha reclamado un objetivo.
                String[] coords = msg.getContent().split(",");
                Point objReclamado = new Point(Integer.parseInt(coords[0]), Integer.parseInt(coords[1]));
                
                // Si yo iba a por ese objetivo, lo abandono para no chocar (Coordinación)
                if (objetivoAsignado != null && objetivoAsignado.equals(objReclamado)) {
                    objetivoAsignado = null; 
                }
            } else {
                block();
            }
        }
    }

    protected void takeDown() {
        try { DFService.deregister(this); } catch (Exception e) {}
        SimuladorSMA.robots.remove(this);
    }
}
