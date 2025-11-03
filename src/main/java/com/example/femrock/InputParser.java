package main.java.com.example.femrock;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.core.type.TypeReference;
import java.io.File;
import java.util.*;

/*
 Expected JSON schema (example provided later):
 {
   "nodes":[ {"id":0,"x":0,"y":0,"z":0}, ... ],
   "elements":[ {"id":0,"nodes":[0,1,2,3],"material":"m1", "stiffnessScale":1.0}, ...],
   "materials":[ {"id":"m1","E":1e9,"nu":0.25,"strength":5e6}, ...],
   "loads":[ {"nodeId":0,"fx":0,"fy":0,"fz":-100} ],
   "bcs":[ {"nodeId":0,"ux":true,"uy":true,"uz":true} ],
   "environment": {"temperature":10,"humidity":0.1}
 }
*/
public class InputParser {
    private final ObjectMapper mapper = new ObjectMapper();
    public static class MeshInput {
        public List<Map<String,Object>> nodes;
        public List<Map<String,Object>> elements;
        public List<Map<String,Object>> materials;
        public List<Map<String,Object>> loads;
        public List<Map<String,Object>> bcs;
        public Map<String,Object> environment;
    }
    public Mesh loadFromFile(String path, List<Load> loadList, List<BoundaryCondition> bcList, Environment[] envOut, Map<Integer,Double> elementScale){
        try{
            MeshInput mi = mapper.readValue(new File(path), MeshInput.class);
            Mesh mesh = new Mesh();
            // nodes: keep sorted by id; create max id +1 list
            int maxId=-1;
            for(var n : mi.nodes) maxId = Math.max(maxId, (Integer)n.get("id"));
            // ensure list size
            for(int i=0;i<=maxId;i++) mesh.addNode(new Node(i,0,0,0));
            for(var n : mi.nodes){
                int id = (Integer)n.get("id");
                double x = ((Number)n.get("x")).doubleValue();
                double y = ((Number)n.get("y")).doubleValue();
                double z = ((Number)n.get("z")).doubleValue();
                mesh.nodes.set(id, new Node(id,x,y,z));
            }
            // materials
            if(mi.materials!=null){
                for(var m : mi.materials){
                    String id = (String)m.get("id");
                    double E = ((Number)m.get("E")).doubleValue();
                    double nu = ((Number)m.get("nu")).doubleValue();
                    double strength = ((Number)m.get("strength")).doubleValue();
                    mesh.addMaterial(new Material(id,E,nu,strength));
                }
            }
            // elements
            if(mi.elements!=null){
                for(var e : mi.elements){
                    int id = (Integer)e.get("id");
                    ArrayList<Integer> nds = (ArrayList<Integer>) e.get("nodes");
                    String mid = (String)e.get("material");
                    Element el = new Element(id, nds.get(0), nds.get(1), nds.get(2), nds.get(3), mid);
                    mesh.addElement(el);
                    if(e.containsKey("stiffnessScale")){
                        double s = ((Number)e.get("stiffnessScale")).doubleValue();
                        elementScale.put(id, s);
                    }
                }
            }
            // loads
            if(mi.loads!=null){
                for(var l : mi.loads){
                    int nid = (Integer)l.get("nodeId");
                    double fx = ((Number)l.get("fx")).doubleValue();
                    double fy = ((Number)l.get("fy")).doubleValue();
                    double fz = ((Number)l.get("fz")).doubleValue();
                    loadList.add(new Load(nid,fx,fy,fz));
                }
            }
            // bcs
            if(mi.bcs!=null){
                for(var b : mi.bcs){
                    int nid = (Integer)b.get("nodeId");
                    boolean ux = (Boolean)b.getOrDefault("ux", false);
                    boolean uy = (Boolean)b.getOrDefault("uy", false);
                    boolean uz = (Boolean)b.getOrDefault("uz", false);
                    bcList.add(new BoundaryCondition(nid,ux,uy,uz));
                }
            }
            // env
            if(mi.environment!=null){
                double temp = ((Number)mi.environment.getOrDefault("temperature",0)).doubleValue();
                double hum  = ((Number)mi.environment.getOrDefault("humidity",0)).doubleValue();
                envOut[0] = new Environment(temp, hum);
            } else envOut[0]= new Environment(10,0.0);
            return mesh;
        }catch(Exception ex){
            throw new RuntimeException(ex);
        }
    }
}

