import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SimuladorSMA extends JPanel {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;
    
    // Lista compartida para que la GUI dibuje a los agentes y los objetivos
    public static List<AgenteRobot> robots = Collections.synchronizedList(new ArrayList<>());
    public static List<Point> objetivos = Collections.synchronizedList(new ArrayList<>());
    public static int objetivosRecolectados = 0;

    public SimuladorSMA() {
        // Generar 10 objetivos aleatorios en el mapa
        for (int i = 0; i < 10; i++) {
            objetivos.add(new Point((int)(Math.random() * (WIDTH - 40) + 20), (int)(Math.random() * (HEIGHT - 40) + 20)));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setColor(new Color(30, 30, 30));
        g2d.fillRect(0, 0, WIDTH, HEIGHT);

        // Dibujar objetivos
        g2d.setColor(Color.YELLOW);
        synchronized (objetivos) {
            for (Point p : objetivos) {
                g2d.fillOval(p.x - 5, p.y - 5, 10, 10);
            }
        }

        // Dibujar robots
        synchronized (robots) {
            for (AgenteRobot r : robots) {
                g2d.setColor(r.color);
                g2d.fillOval((int)r.x - 10, (int)r.y - 10, 20, 20);
                g2d.setColor(Color.WHITE);
                g2d.drawString(r.getLocalName(), (int)r.x - 15, (int)r.y - 15);
                
                // Si tiene objetivo, dibujar un anillo
                if (r.objetivoAsignado != null) {
                    g2d.drawOval((int)r.x - 15, (int)r.y - 15, 30, 30);
                }
            }
        }

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        g2d.drawString("Objetivos Recolectados: " + objetivosRecolectados + " / 10", 10, 20);
    }

    public static void main(String[] args) {
        // 1. Iniciar la Interfaz Gráfica (Swing)
        JFrame frame = new JFrame("SMA Coordinación de Robots - JADE");
        SimuladorSMA simulador = new SimuladorSMA();
        frame.add(simulador);
        frame.setSize(WIDTH, HEIGHT);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        // Hilo para refrescar la pantalla a 60 FPS
        new Thread(() -> {
            while (true) {
                simulador.repaint();
                try { Thread.sleep(16); } catch (InterruptedException e) {}
            }
        }).start();

        // 2. Iniciar la plataforma JADE programáticamente
        Runtime rt = Runtime.instance();
        Profile profile = new ProfileImpl();
        profile.setParameter(Profile.MAIN_HOST, "localhost");
        profile.setParameter(Profile.GUI, "true"); // Muestra la interfaz RMA de JADE
        ContainerController container = rt.createMainContainer(profile);

        // 3. Crear y arrancar los agentes robot
        try {
            for (int i = 1; i <= 5; i++) {
                AgentController agent = container.createNewAgent("Robot-" + i, "AgenteRobot", new Object[]{});
                agent.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
