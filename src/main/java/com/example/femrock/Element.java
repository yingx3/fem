package main.java.com.example.femrock;


import org.ejml.simple.SimpleMatrix;
import java.util.List;

/**
 * 四面体单元（线性 4 节点）
 * 节点索引以 Mesh 中的节点列表为准。
 */
public class Element {
    public final int id;
    public final int[] nodeIds; // length 4
    public final String materialId;
    // constructor
    public Element(int id, int n0, int n1, int n2, int n3, String materialId){
        this.id=id;
        this.nodeIds=new int[]{n0,n1,n2,n3};
        this.materialId=materialId;
    }

    // compute element stiffness (12x12) using linear tetra formulation
    // nodes: list indexed by node id (we'll map id->Node outside)
    public SimpleMatrix computeKe(List<Node> nodes, Material mat, double stiffnessScale){
        // retrieve node coords
        Node n0 = nodes.get(nodeIds[0]);
        Node n1 = nodes.get(nodeIds[1]);
        Node n2 = nodes.get(nodeIds[2]);
        Node n3 = nodes.get(nodeIds[3]);

        // build matrix for volume and B
        double x0=n0.x, y0=n0.y, z0=n0.z;
        double x1=n1.x, y1=n1.y, z1=n1.z;
        double x2=n2.x, y2=n2.y, z2=n2.z;
        double x3=n3.x, y3=n3.y, z3=n3.z;

        // compute 3x3 subdeterminants for volume
        double a1 = x1 - x0, b1 = y1 - y0, c1 = z1 - z0;
        double a2 = x2 - x0, b2 = y2 - y0, c2 = z2 - z0;
        double a3 = x3 - x0, b3 = y3 - y0, c3 = z3 - z0;
        double detJ = a1*(b2*c3 - b3*c2) - b1*(a2*c3 - a3*c2) + c1*(a2*b3 - a3*b2);
        double vol = Math.abs(detJ)/6.0;
        if(vol<=0) vol = 1e-15; // avoid zero

        // compute gradient of shape functions (constant for linear tet)
        // Using formula: grad(Ni) = 1/(6V) * [coeffs]
        double[][] grads = new double[4][3]; // grad for each node
        // build matrix of coordinates
        double[][] M = {
                {1, x0, y0, z0},
                {1, x1, y1, z1},
                {1, x2, y2, z2},
                {1, x3, y3, z3}
        };
        // for linear tet, coefficients from minors
        // Compute cofactors for each Ni:
        for(int i=0;i<4;i++){
            int r0 = (i==0?1:0);
            // Instead of generic minors, use explicit formula:
        }
        // We'll compute grads using method: solve for shape function coefficients alpha,beta,gamma,delta: Ni = ai + bi*x + ci*y + di*z
        // Create A * coeff = e_i
        SimpleMatrix A = new SimpleMatrix(4,4);
        A.set(0,0,1); A.set(0,1,x0); A.set(0,2,y0); A.set(0,3,z0);
        A.set(1,0,1); A.set(1,1,x1); A.set(1,2,y1); A.set(1,3,z1);
        A.set(2,0,1); A.set(2,1,x2); A.set(2,2,y2); A.set(2,3,z2);
        A.set(3,0,1); A.set(3,1,x3); A.set(3,2,y3); A.set(3,3,z3);

        SimpleMatrix Ainv = A.invert();

        // build B matrix (6 x 12)
        SimpleMatrix B = new SimpleMatrix(6,12);
        for(int i=0;i<4;i++){
            // e_i vector
            SimpleMatrix ei = new SimpleMatrix(4,1);
            ei.set(i,0,1.0);
            SimpleMatrix coeff = Ainv.mult(ei); // [ai, bi, ci, di]^T
            double bi = coeff.get(1,0);
            double ci = coeff.get(2,0);
            double di = coeff.get(3,0);
            // fill into B
            int col = i*3;
            // strain components: [εx, εy, εz, γxy, γyz, γzx] in engineering shear
            B.set(0,col+0,bi); B.set(0,col+1,0);  B.set(0,col+2,0);
            B.set(1,col+0,0);  B.set(1,col+1,ci); B.set(1,col+2,0);
            B.set(2,col+0,0);  B.set(2,col+1,0);  B.set(2,col+2,di);
            B.set(3,col+0,ci); B.set(3,col+1,bi); B.set(3,col+2,0);
            B.set(4,col+0,0);  B.set(4,col+1,di); B.set(4,col+2,ci);
            B.set(5,col+0,di); B.set(5,col+1,0);  B.set(5,col+2,bi);
        }

        // Constitutive matrix D for isotropic linear elasticity (6x6)
        double E = mat.E * stiffnessScale;
        double nu = mat.nu;
        double factor = E / ((1+nu)*(1-2*nu));
        SimpleMatrix D = new SimpleMatrix(6,6);
        double lam = nu*E/((1+nu)*(1-2*nu));
        double mu = E/(2*(1+nu));
        // fill D (Voigt)
        for(int i=0;i<3;i++){
            for(int j=0;j<3;j++){
                D.set(i,j, lam + (i==j?2*mu:0));
            }
        }
        D.set(3,3, mu);
        D.set(4,4, mu);
        D.set(5,5, mu);

        // Ke = B^T * D * B * volume
        SimpleMatrix Bt = B.transpose();
        SimpleMatrix Ke = Bt.mult(D).mult(B).scale(vol);
        return Ke;
    }

    // helper to compute von Mises from nodal displacements (12x1)
    public double computeVonMises(SimpleMatrix elementDisp, List<Node> nodes){
        // elementDisp is 12x1 (u1,v1,w1,...)
        // compute strain = B * disp  (we need B; compute similar to above quickly)
        // For brevity, we recompute B same way (could refactor)
        Node n0 = nodes.get(nodeIds[0]);
        Node n1 = nodes.get(nodeIds[1]);
        Node n2 = nodes.get(nodeIds[2]);
        Node n3 = nodes.get(nodeIds[3]);
        double x0=n0.x, y0=n0.y, z0=n0.z;
        double x1=n1.x, y1=n1.y, z1=n1.z;
        double x2=n2.x, y2=n2.y, z2=n2.z;
        double x3=n3.x, y3=n3.y, z3=n3.z;
        SimpleMatrix A = new SimpleMatrix(4,4);
        A.set(0,0,1); A.set(0,1,x0); A.set(0,2,y0); A.set(0,3,z0);
        A.set(1,0,1); A.set(1,1,x1); A.set(1,2,y1); A.set(1,3,z1);
        A.set(2,0,1); A.set(2,1,x2); A.set(2,2,y2); A.set(2,3,z2);
        A.set(3,0,1); A.set(3,1,x3); A.set(3,2,y3); A.set(3,3,z3);
        SimpleMatrix Ainv = A.invert();
        SimpleMatrix B = new SimpleMatrix(6,12);
        for(int i=0;i<4;i++){
            SimpleMatrix ei = new SimpleMatrix(4,1);
            ei.set(i,0,1.0);
            SimpleMatrix coeff = Ainv.mult(ei);
            double bi = coeff.get(1,0);
            double ci = coeff.get(2,0);
            double di = coeff.get(3,0);
            int col = i*3;
            B.set(0,col+0,bi); B.set(0,col+1,0);  B.set(0,col+2,0);
            B.set(1,col+0,0);  B.set(1,col+1,ci); B.set(1,col+2,0);
            B.set(2,col+0,0);  B.set(2,col+1,0);  B.set(2,col+2,di);
            B.set(3,col+0,ci); B.set(3,col+1,bi); B.set(3,col+2,0);
            B.set(4,col+0,0);  B.set(4,col+1,di); B.set(4,col+2,ci);
            B.set(5,col+0,di); B.set(5,col+1,0);  B.set(5,col+2,bi);
        }
        SimpleMatrix strain = B.mult(elementDisp); // 6x1
        double ex = strain.get(0,0), ey = strain.get(1,0), ez = strain.get(2,0);
        double gxy = strain.get(3,0), gyz = strain.get(4,0), gzx = strain.get(5,0);
        // engineering shear: γxy = gxy, etc.
        // convert to stress using plane? we don't have D here, so we'll compute approximate von Mises from strains * E/(1+nu) as approximation
        // For better accuracy, caller can supply D. Here use equivalent stress = E/(1+nu) * sqrt(0.5*((ex-ey)^2 + (ey-ez)^2 + (ez-ex)^2) + 3/4*(gxy^2+gyz^2+gzx^2))
        // This is heuristic but ok for detecting overstress.
        double Eapprox = 1.0; // caller should multiply by E outside; but we'll let caller handle mapping
        double s = Math.sqrt(0.5*((ex-ey)*(ex-ey)+(ey-ez)*(ey-ez)+(ez-ex)*(ez-ex)) + 0.75*(gxy*gxy+gyz*gyz+gzx*gzx));
        return s;
    }
}
