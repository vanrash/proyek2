import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class Main {

    public static void main(String[] args) {
        if(args.length==3){
            jalankan(args[0], args[1], args[2]);
        }
        else if(args.length==0){
            for(int i=1; i<=3; i++){
                String fileMahasiswa= "mhs_0"+i+".txt";
                System.out.println("===== "+fileMahasiswa+" =====");
                jalankan("matakuliah.csv", "prasyarat.csv", fileMahasiswa);
                System.out.println();
            }
        }
        else{
            System.out.println("Pemakaian: java Main <matakuliah.csv> <prasyarat.csv> <mhs_xx.txt>");
        }
    }

    static void jalankan(String fileMataKuliah, String filePrasyarat, String fileMahasiswa){
        try{
            LinkedList semua= bacaMataKuliah(fileMataKuliah);
            bacaPrasyarat(filePrasyarat, semua);
            String semester= bacaMahasiswa(fileMahasiswa, semua);
            if(semester==null){
                System.out.println("semester_berikutnya harus ganjil atau genap");
                return;
            }
            tampilkanRekomendasi(semua, semester);
        }
        catch(IOException e){
            System.out.println("Gagal membaca berkas: "+e.getMessage());
        }
    }

    static String bersih(String teks){
        return teks.replace("\uFEFF", "").trim();
    }

    static LinkedList bacaMataKuliah(String path) throws IOException{
        LinkedList semua= new LinkedList();
        BufferedReader br= new BufferedReader(new FileReader(path));
        String baris= br.readLine();
        while((baris= br.readLine())!=null){
            baris= bersih(baris);
            if(baris.isEmpty()){
                continue;
            }
            String[] data= baris.split(";");
            if(data.length<5){
                System.err.println("Baris MK diabaikan: "+baris);
                continue;
            }
            semua.add(new MataKuliah(bersih(data[0]), bersih(data[1]), Integer.parseInt(bersih(data[2])), bersih(data[4])));
        }
        br.close();
        return semua;
    }

    static void bacaPrasyarat(String path, LinkedList semua) throws IOException{
        BufferedReader br= new BufferedReader(new FileReader(path));
        String baris= br.readLine();
        while((baris= br.readLine())!=null){
            baris= bersih(baris);
            if(baris.isEmpty()){
                continue;
            }
            String[] data= baris.split(";");
            MataKuliah prasyarat= null;
            MataKuliah mk= null;
            if(data.length>=2){
                prasyarat= semua.findByKode(bersih(data[0]));
                mk= semua.findByKode(bersih(data[1]));
            }
            if(prasyarat==null || mk==null){
                System.err.println("Baris prasyarat diabaikan: "+baris);
                continue;
            }
            mk.daftarPrasyarat.add(prasyarat);
        }
        br.close();
    }

    static String bacaMahasiswa(String path, LinkedList semua) throws IOException{
        String semester= null;
        BufferedReader br= new BufferedReader(new FileReader(path));
        String baris;
        while((baris= br.readLine())!=null){
            baris= bersih(baris);
            int sama= baris.indexOf('=');
            if(sama<0){
                continue;
            }
            String kunci= baris.substring(0, sama).trim().toLowerCase();
            String nilai= baris.substring(sama+1).trim();
            if(kunci.equals("semester_berikutnya")){
                semester= nilai.toLowerCase();
            }
            else if(kunci.equals("lulus")){
                String[] daftarKode= nilai.split(",");
                for(int i=0; i<daftarKode.length; i++){
                    String kode= bersih(daftarKode[i]);
                    if(kode.isEmpty()){
                        continue;
                    }
                    MataKuliah mk= semua.findByKode(kode);
                    if(mk==null){
                        System.err.println("Peringatan: kode MK tidak dikenal: "+kode);
                    }
                    else{
                        mk.lulus= true;
                    }
                }
            }
        }
        br.close();
        if(semester==null || !(semester.equals("ganjil") || semester.equals("genap"))){
            return null;
        }
        return semester;
    }

    static String isiSpasi(String teks, int lebar){
        String hasil= teks;
        while(hasil.length()<lebar){
            hasil+= " ";
        }
        return hasil;
    }

    static boolean ditawarkan(MataKuliah mk, String semester){
        return mk.Semester.equalsIgnoreCase("Keduanya") || mk.Semester.equalsIgnoreCase(semester);
    }

    static String gabungKode(LinkedList daftar){
        String hasil= "";
        Node temp= daftar.head;
        while(temp!=null){
            if(!hasil.isEmpty()){
                hasil+= ", ";
            }
            hasil+= temp.data.kodeMK;
            temp= temp.next;
        }
        return hasil;
    }

    static void tampilkanRekomendasi(LinkedList semua, String semester){
        GraphKurikulum graph= new GraphKurikulum(semua);
        LinkedList bisa= new LinkedList();
        String belumBisa= "";

        Node temp= semua.head;
        while(temp!=null){
            MataKuliah mk= temp.data;
            temp= temp.next;
            if(mk.lulus){
                continue;
            }
            if(!ditawarkan(mk, semester)){
                continue;
            }
            if(mk.kodeMK.equalsIgnoreCase("SKR")){
                if(graph.sisaMKWajib().size==0){
                    bisa.add(mk);
                }
                continue;
            }
            LinkedList kurang= graph.prasyaratBelumLulus(mk);
            if(kurang.size==0){
                bisa.add(mk);
            }
            else{
                belumBisa+= mk.kodeMK+": belum lulus "+gabungKode(kurang)+"\n";
            }
        }

        int lebarKode= 0;
        int lebarNama= 0;
        temp= bisa.head;
        while(temp!=null){
            if(temp.data.kodeMK.length()>lebarKode){
                lebarKode= temp.data.kodeMK.length();
            }
            if(temp.data.NamaMK.length()>lebarNama){
                lebarNama= temp.data.NamaMK.length();
            }
            temp= temp.next;
        }
        lebarKode+= 2;
        lebarNama+= 4;

        System.out.println("Daftar MK yang bisa diambil:");
        if(bisa.size==0){
            System.out.println("(tidak ada)");
        }
        int nomor= 1;
        temp= bisa.head;
        while(temp!=null){
            String no= nomor+"";
            if(nomor<10){
                no= " "+no;
            }
            System.out.println(no+". "+isiSpasi(temp.data.kodeMK, lebarKode)+isiSpasi(temp.data.NamaMK, lebarNama)+temp.data.sks+" SKS");
            nomor++;
            temp= temp.next;
        }

        System.out.println();
        System.out.println();
        System.out.println("Daftar MK yang belum bisa diambil semester depan:");
        if(belumBisa.isEmpty()){
            System.out.println("(tidak ada)");
        }
        else{
            System.out.print(belumBisa);
        }
    }
}