package main.java.com.example.femrock;

public class Environment {
    public final double temperature; // C
    public final double humidity; // 0..1
    public Environment(double temperature, double humidity){
        this.temperature=temperature; this.humidity=humidity;
    }
    // Could add modifiers, e.g., reduce E with saturation (simple model)
    public double stiffnessScaleByEnv(){
        double scale = 1.0;
        // example: high humidity reduces stiffness a bit
        scale *= (1.0 - 0.2 * humidity); // up to 20% reduction
        // temperature effect example (linear)
        if(temperature>40) scale *= 0.95;
        if(temperature<-10) scale *= 0.98;
        return Math.max(0.1, scale);
    }
}
