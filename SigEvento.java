import java.time.LocalDate;
import java.util.*;

public class SigEvento {
    static final Scanner sc = new Scanner(System.in);
    static final List<Usuario> usuarios = new ArrayList<>();
    static final List<Evento> eventos = new ArrayList<>();
    static final List<LocalEvento> locais = new ArrayList<>();
    static int proximoId = 1;

    public static void main(String[] args) {
        usuarios.add(new Gerente(proximoId++, "Gerente", "gerente@sigevento.com", "123456", "00000000000"));
        System.out.println("=== SIGEVENTO ===\nAcesso inicial: gerente@sigevento.com / 123456");
        while (true) {
            System.out.println("\n1- Login  2- Criar conta  0- Sair");
            int op = inteiro("Opção: ");
            if (op == 0) break;
            if (op == 2) cadastrarParticipante();
            if (op == 1) {
                Usuario u = autenticar();
                if (u != null) menu(u);
                else System.out.println("Login inválido.");
            }
        }
        System.out.println("Encerrado. Os dados em memória foram perdidos.");
    }

    static void menu(Usuario u) {
        boolean sair = false;
        while (!sair) {
            System.out.println("\nOlá, " + u.nome + " | Perfil: " + u.tipo());
            System.out.println("1- Listar eventos\n2- Ver meus dados\n3- Alterar meus dados\n4- Excluir minha conta");
            if (u instanceof Participante) System.out.println("5- Inscrever-se em evento\n6- Cancelar inscrição\n7- Minhas inscrições\n8- Ver certificados");
            if (u instanceof Organizador || u instanceof Gerente) System.out.println("9- Cadastrar evento\n10- Gerenciar meus eventos\n11- Marcar presença\n12- Cadastrar local");
            if (u instanceof Gerente) System.out.println("13- Listar usuários\n14- Aprovar solicitações de exclusão");
            System.out.println("0- Sair da conta");
            int op = inteiro("Opção: ");
            switch (op) {
                case 0 -> sair = true;
                case 1 -> listarEventos(u);
                case 2 -> System.out.println(u);
                case 3 -> alterarDados(u);
                case 4 -> { usuarios.remove(u); sair = true; }
                case 5 -> { if (u instanceof Participante p) inscrever(p); else invalida(); }
                case 6 -> { if (u instanceof Participante p) cancelar(p); else invalida(); }
                case 7 -> { if (u instanceof Participante p) minhasInscricoes(p); else invalida(); }
                case 8 -> { if (u instanceof Participante p) certificados(p); else invalida(); }
                case 9 -> { if (u instanceof Organizador || u instanceof Gerente) cadastrarEvento(u); else invalida(); }
                case 10 -> { if (u instanceof Organizador || u instanceof Gerente) gerenciarEventos(u); else invalida(); }
                case 11 -> { if (u instanceof Organizador || u instanceof Gerente) marcarPresenca(u); else invalida(); }
                case 12 -> { if (u instanceof Organizador || u instanceof Gerente) cadastrarLocal(); else invalida(); }
                case 13 -> { if (u instanceof Gerente) listarUsuarios(); else invalida(); }
                case 14 -> { if (u instanceof Gerente) aprovarExclusoes(); else invalida(); }
                default -> invalida();
            }
        }
    }

    static Usuario autenticar() {
        String email = ler("E-mail: "); String senha = ler("Senha: ");
        for (Usuario u : usuarios) if (u.email.equalsIgnoreCase(email) && u.senha.equals(senha) && u.ativo) return u;
        return null;
    }
    static void cadastrarParticipante() {
        String nome = ler("Nome: "); String email = ler("E-mail: ");
        if (emailExiste(email)) { System.out.println("E-mail já cadastrado."); return; }
        String cpf = ler("CPF: "); String senha = ler("Senha: ");
        usuarios.add(new Participante(proximoId++, nome, email, senha, cpf));
        System.out.println("Participante cadastrado.");
    }
    static void cadastrarEvento(Usuario autor) {
        String nome = ler("Nome do evento: "); String desc = ler("Descrição: ");
        LocalDate inicio = data("Data de início (AAAA-MM-DD): ");
        LocalDate fim = data("Data de término (AAAA-MM-DD): ");
        if (fim.isBefore(inicio)) { System.out.println("A data final não pode anteceder a inicial."); return; }
        int max = inteiro("Quantidade máxima: "); int min = inteiro("Quantidade mínima: ");
        if (min < 0 || max < 1 || min > max) { System.out.println("Limites de participantes inválidos."); return; }
        listarLocais(); int idLocal = inteiro("ID do local (0 para nenhum): ");
        LocalEvento local = idLocal == 0 ? null : buscarLocal(idLocal);
        boolean publico = ler("Evento público? (s/n): ").equalsIgnoreCase("s");
        Evento e = new Evento(proximoId++, nome, desc, inicio, fim, min, max, publico, autor.id, local);
        eventos.add(e); System.out.println("Evento cadastrado. ID: " + e.id);
    }
    static void listarEventos(Usuario u) {
        if (eventos.isEmpty()) { System.out.println("Nenhum evento cadastrado."); return; }
        for (Evento e : eventos) if (e.publico || u instanceof Gerente || (u instanceof Organizador && e.organizadorId == u.id) || e.convidados.contains(u.email)) System.out.println(e);
    }
    static void gerenciarEventos(Usuario u) {
        listarEventos(u); int id = inteiro("ID do evento para gerenciar (0 voltar): "); if (id == 0) return;
        Evento e = buscarEvento(id); if (e == null || (!(u instanceof Gerente) && e.organizadorId != u.id)) { System.out.println("Evento não encontrado ou sem permissão."); return; }
        System.out.println("1- Alterar descrição  2- Solicitar exclusão  3- Convidar participante  4- Ver inscritos");
        int op = inteiro("Opção: ");
        if (op == 1) e.descricao = ler("Nova descrição: ");
        else if (op == 2) { e.exclusaoPendente = true; System.out.println("Solicitação enviada ao gerente."); }
        else if (op == 3) { String email = ler("E-mail do convidado: "); e.convidados.add(email); System.out.println("Convite registrado (controle local; não envia e-mail)."); }
        else if (op == 4) for (Inscricao i : e.inscricoes) System.out.println(i.participante.nome + " | presença: " + i.presente);
    }
    static void inscrever(Participante p) {
        listarEventos(p); Evento e = buscarEvento(inteiro("ID do evento: "));
        if (e == null || (!e.publico && !e.convidados.contains(p.email))) { System.out.println("Evento indisponível para este usuário."); return; }
        if (e.inscricoes.stream().anyMatch(i -> i.participante.id == p.id)) { System.out.println("Você já está inscrito."); return; }
        if (e.inscricoes.size() >= e.max) { System.out.println("Evento lotado."); return; }
        e.inscricoes.add(new Inscricao(p)); System.out.println("Inscrição realizada.");
    }
    static void cancelar(Participante p) {
        Evento e = buscarEvento(inteiro("ID do evento: ")); if (e == null) return;
        boolean ok = e.inscricoes.removeIf(i -> i.participante.id == p.id); System.out.println(ok ? "Inscrição cancelada." : "Inscrição não encontrada.");
    }
    static void minhasInscricoes(Participante p) {
        for (Evento e : eventos) for (Inscricao i : e.inscricoes) if (i.participante.id == p.id) System.out.println(e);
    }
    static void marcarPresenca(Usuario u) {
        Evento e = buscarEvento(inteiro("ID do evento: ")); if (e == null || (!(u instanceof Gerente) && e.organizadorId != u.id)) { System.out.println("Evento não encontrado ou sem permissão."); return; }
        for (int n=0;n<e.inscricoes.size();n++) System.out.println(n+1+" - "+e.inscricoes.get(n).participante.nome);
        int n = inteiro("Número do participante: ") - 1;
        if (n >= 0 && n < e.inscricoes.size()) { e.inscricoes.get(n).presente = true; System.out.println("Presença marcada."); } else System.out.println("Opção inválida.");
    }
    static void certificados(Participante p) {
        for (Evento e : eventos) for (Inscricao i : e.inscricoes) if (i.participante.id == p.id && i.presente)
            System.out.println("CERTIFICADO | " + p.nome + " | Evento: " + e.nome + " | Carga horária: " + e.horas + "h | Código: SIG-" + e.id + "-" + p.id);
    }
    static void cadastrarLocal() { String nome=ler("Nome do local: "); String endereco=ler("Endereço: "); locais.add(new LocalEvento(proximoId++,nome,endereco)); System.out.println("Local cadastrado."); }
    static void listarLocais() { for (LocalEvento l:locais) System.out.println(l); }
    static LocalEvento buscarLocal(int id) { return locais.stream().filter(l->l.id==id).findFirst().orElse(null); }
    static Evento buscarEvento(int id) { return eventos.stream().filter(e->e.id==id).findFirst().orElse(null); }
    static void listarUsuarios() { for (Usuario u:usuarios) System.out.println(u); }
    static void aprovarExclusoes() { for (Iterator<Evento> it=eventos.iterator();it.hasNext();) { Evento e=it.next(); if(e.exclusaoPendente) { System.out.println(e); if(ler("Excluir este evento? (s/n): ").equalsIgnoreCase("s")) it.remove(); } } }
    static void alterarDados(Usuario u) { u.nome=ler("Novo nome: "); u.telefone=ler("Novo telefone: "); System.out.println("Dados alterados."); }
    static boolean emailExiste(String email) { return usuarios.stream().anyMatch(u->u.email.equalsIgnoreCase(email)); }
    static String ler(String msg) { System.out.print(msg); return sc.nextLine().trim(); }
    static int inteiro(String msg) { while(true) try { return Integer.parseInt(ler(msg)); } catch(NumberFormatException e) { System.out.println("Digite um número válido."); } }
    static LocalDate data(String msg) { while(true) try { return LocalDate.parse(ler(msg)); } catch(Exception e) { System.out.println("Use o formato AAAA-MM-DD."); } }
    static void invalida() { System.out.println("Opção inválida ou acesso não permitido."); }

    static abstract class Usuario {
        int id; String nome,email,senha,cpf,telefone=""; boolean ativo=true;
        Usuario(int id,String nome,String email,String senha,String cpf){this.id=id;this.nome=nome;this.email=email;this.senha=senha;this.cpf=cpf;}
        abstract String tipo();
        public String toString(){return id+" | "+nome+" | "+email+" | "+tipo();}
    }
    static class Gerente extends Usuario { Gerente(int i,String n,String e,String s,String c){super(i,n,e,s,c);} String tipo(){return "GERENTE";} }
    static class Organizador extends Usuario { Organizador(int i,String n,String e,String s,String c){super(i,n,e,s,c);} String tipo(){return "ORGANIZADOR";} }
    static class Participante extends Usuario { Participante(int i,String n,String e,String s,String c){super(i,n,e,s,c);} String tipo(){return "PARTICIPANTE";} }
    static class LocalEvento { int id; String nome,endereco; LocalEvento(int i,String n,String e){id=i;nome=n;endereco=e;} public String toString(){return id+" | "+nome+" | "+endereco;} }
    static class Evento {
        int id,min,max,organizadorId,horas=8; String nome,descricao; LocalDate inicio,fim; boolean publico,exclusaoPendente;
        LocalEvento local; List<Inscricao> inscricoes=new ArrayList<>(); Set<String> convidados=new HashSet<>();
        Evento(int id,String n,String d,LocalDate a,LocalDate f,int min,int max,boolean pub,int org,LocalEvento l){this.id=id;nome=n;descricao=d;inicio=a;fim=f;this.min=min;this.max=max;publico=pub;organizadorId=org;local=l;}
        public String toString(){return "ID "+id+" | "+nome+" | "+inicio+" até "+fim+" | "+(publico?"Público":"Privado")+" | inscritos: "+inscricoes.size()+"/"+max+" | local: "+(local==null?"não definido":local.nome)+" | "+descricao;}
    }
    static class Inscricao { Participante participante; boolean presente; LocalDate data=LocalDate.now(); Inscricao(Participante p){participante=p;} }
}
