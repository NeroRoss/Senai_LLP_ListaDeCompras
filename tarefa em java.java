
import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class JavaApplication2 {


    enum Unidades {
        UN, CX, KG, LT;

        static Unidades parse(String s) {
            if (s == null) return null;
            try { return Unidades.valueOf(s.trim().toUpperCase()); }
            catch (Exception e) { return null; }
        }
    }

    static class ListaItem {
        String descricao;
        Unidades unidade;
        double quantidade;

        ListaItem(String descricao, Unidades unidade, double quantidade) {
            this.descricao = descricao;
            this.unidade = unidade;
            this.quantidade = quantidade;
        }
    }

    static class ItemCompra {
        ListaItem item;
        double precoUnitario;
        double quantidadeComprada;
        boolean emFalta;

        ItemCompra(ListaItem item) {
            this.item = item;
            this.quantidadeComprada = item.quantidade;
        }

        double total() {
            return emFalta ? 0 : precoUnitario * quantidadeComprada;
        }
    }

    static class ListaCompras {
        String nome;
        List<ListaItem> itens = new ArrayList<>();
        List<ItemCompra> compra = new ArrayList<>();
        boolean compraRealizada = false;

        ListaCompras(String nome) { this.nome = nome; }

        double totalCompra() {
            return compra.stream().mapToDouble(ItemCompra::total).sum();
        }

        double totalQuantidade() {
            return compra.stream()
                .filter(ic -> !ic.emFalta)
                .mapToDouble(ic -> ic.quantidadeComprada)
                .sum();
        }
    }



    static final String ARQUIVO = "listas_compras.json";

    static List<ListaCompras> todasListas = new ArrayList<>();

    static void loadDados() {
        File f = new File(ARQUIVO);
        if (!f.exists()) return;
        try {
            String json = new String(Files.readAllBytes(f.toPath()));
            todasListas = parseListasJson(json);
        } catch (IOException e) {
            System.out.println("[!] Erro ao carregar dados: " + e.getMessage());
        }
    }

    static void salvarDados() {
        try {
            StringBuilder sb = new StringBuilder("[\n");
            for (int i = 0; i < todasListas.size(); i++) {
                sb.append(listaToJson(todasListas.get(i)));
                if (i < todasListas.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("]");
            Files.write(Paths.get(ARQUIVO), sb.toString().getBytes());
        } catch (IOException e) {
            System.out.println("[!] Erro ao salvar dados: " + e.getMessage());
        }
    }

    static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    static String qtdStr(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    static String listaToJson(ListaCompras l) {
        StringBuilder sb = new StringBuilder();
        sb.append("  {\n");
        sb.append("    \"nome\": \"").append(esc(l.nome)).append("\",\n");
        sb.append("    \"compraRealizada\": ").append(l.compraRealizada).append(",\n");
        sb.append("    \"itens\": [\n");
        for (int i = 0; i < l.itens.size(); i++) {
            ListaItem il = l.itens.get(i);
            sb.append("      {\"descricao\":\"").append(esc(il.descricao))
              .append("\",\"unidade\":\"").append(il.unidade.name())
              .append("\",\"quantidade\":").append(il.quantidade).append("}");
            if (i < l.itens.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("    ],\n");
        sb.append("    \"compra\": [\n");
        for (int i = 0; i < l.compra.size(); i++) {
            ItemCompra ic = l.compra.get(i);
            sb.append("      {\"descricao\":\"").append(esc(ic.item.descricao))
              .append("\",\"unidade\":\"").append(ic.item.unidade.name())
              .append("\",\"qtdPlan\":").append(ic.item.quantidade)
              .append(",\"preco\":").append(ic.precoUnitario)
              .append(",\"qtdComp\":").append(ic.quantidadeComprada)
              .append(",\"emFalta\":").append(ic.emFalta).append("}");
            if (i < l.compra.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("    ]\n");
        sb.append("  }");
        return sb.toString();
    }

    static List<ListaCompras> parseListasJson(String json) {
        List<ListaCompras> result = new ArrayList<>();
        List<String> objs = extrairObjetos(json.trim().substring(1, json.trim().lastIndexOf(']')));
        for (String obj : objs) {
            ListaCompras l = parseListaJson(obj.trim());
            if (l != null) result.add(l);
        }
        return result;
    }

    static ListaCompras parseListaJson(String json) {
        try {
            String nome = lerStr(json, "nome");
            boolean comp = Boolean.parseBoolean(lerVal(json, "compraRealizada"));
            ListaCompras l = new ListaCompras(nome);
            l.compraRealizada = comp;

            String itensArr = lerArray(json, "itens");
            for (String o : extrairObjetos(itensArr)) {
                String d = lerStr(o, "descricao");
                Unidades u = Unidades.parse(lerStr(o, "unidade"));
                double q = Double.parseDouble(lerVal(o, "quantidade"));
                l.itens.add(new ListaItem(d, u, q));
            }

            String compArr = lerArray(json, "compra");
            for (String o : extrairObjetos(compArr)) {
                String d = lerStr(o, "descricao");
                Unidades u = Unidades.parse(lerStr(o, "unidade"));
                double qp = Double.parseDouble(lerVal(o, "qtdPlan"));
                double pr = Double.parseDouble(lerVal(o, "preco"));
                double qc = Double.parseDouble(lerVal(o, "qtdComp"));
                boolean ef = Boolean.parseBoolean(lerVal(o, "emFalta"));
                ItemCompra ic = new ItemCompra(new ListaItem(d, u, qp));
                ic.precoUnitario = pr;
                ic.quantidadeComprada = qc;
                ic.emFalta = ef;
                l.compra.add(ic);
            }
            return l;
        } catch (NumberFormatException e) { return null; }
    }

    static String lerStr(String json, String chave) {
        int idx = json.indexOf("\"" + chave + "\"");
        if (idx < 0) return "";
        int c = json.indexOf(':', idx);
        int q1 = json.indexOf('"', c + 1);
        int q2 = json.indexOf('"', q1 + 1);
        while (q2 > 0 && json.charAt(q2 - 1) == '\\') q2 = json.indexOf('"', q2 + 1);
        return json.substring(q1 + 1, q2).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    static String lerVal(String json, String chave) {
        int idx = json.indexOf("\"" + chave + "\"");
        if (idx < 0) return "0";
        int c = json.indexOf(':', idx);
        int s = c + 1;
        while (s < json.length() && Character.isWhitespace(json.charAt(s))) s++;
        if (json.charAt(s) == '"') return lerStr(json, chave);
        int e = s;
        while (e < json.length() && ",\n\r }]".indexOf(json.charAt(e)) < 0) e++;
        return json.substring(s, e).trim();
    }

    static String lerArray(String json, String chave) {
        int idx = json.indexOf("\"" + chave + "\"");
        if (idx < 0) return "";
        int b = json.indexOf('[', idx);
        if (b < 0) return "";
        int depth = 1, e = b + 1;
        while (e < json.length() && depth > 0) {
            char c = json.charAt(e);
            if (c == '[') depth++;
            else if (c == ']') depth--;
            e++;
        }
        return json.substring(b + 1, e - 1);
    }

    static List<String> extrairObjetos(String s) {
        List<String> objs = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            int start = s.indexOf('{', i);
            if (start < 0) break;
            int depth = 1, e = start + 1;
            while (e < s.length() && depth > 0) {
                char c = s.charAt(e);
                if (c == '{') depth++;
                else if (c == '}') depth--;
                e++;
            }
            objs.add(s.substring(start, e));
            i = e;
        }
        return objs;
    }



    static final Scanner sc = new Scanner(System.in);

    static String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    static String lerComPadrao(String prompt, String padrao) {
        System.out.print(prompt);
        String s = sc.nextLine().trim();
        return s.isEmpty() ? padrao : s;
    }

    static double lerDoubleComPadrao(String prompt, double padrao) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (s.isEmpty()) return padrao;
            try { return Double.parseDouble(s.replace(",", ".")); }
            catch (NumberFormatException e) { System.out.println("   [!] Valor inválido. Tente novamente."); }
        }
    }

    static double lerDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try { return Double.parseDouble(s.replace(",", ".")); }
            catch (NumberFormatException e) { System.out.println("   [!] Valor inválido. Tente novamente."); }
        }
    }


    public static void main(String[] args) {
        loadDados();
        boolean rodando = true;
        while (rodando) {
            System.out.println();
            System.out.println(".------------------.");
            System.out.println("| Gestao de compras|");
            System.out.println("'------------------'");
            System.out.println();
            System.out.println("Selecione a opcao:");
            System.out.println("  1. Nova lista");
            System.out.println("  2. Fazer compras");
            System.out.println("  3. Relatorio");
            System.out.println("  0. Sair");
            System.out.println();
            String op = readLine(">> Opcao: ");
            switch (op) {
                case "1" -> newList();
                case "2" -> shopping();
                case "3" -> relatorio();
                case "0" -> { System.out.println("\nBye Bye"); rodando = false; }
                default  -> System.out.println("\n[!] Opcao invalida.");
            }
        }
    }


    static void newList() {
        String padrao = "lista_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String nome = lerComPadrao("\n>> Nova lista, informe o nome [" + padrao + "]: ", padrao);
        if (nome.isBlank()) nome = padrao;

        ListaCompras lista = new ListaCompras(nome);

        System.out.println();
        while (true) {
            System.out.println(">> ---Informe o item---------");
            String desc = readLine(">> Description: ");
            if (desc.isBlank()) break;

            Unidades un = null;
            while (un == null) {
                un = Unidades.parse(readLine(">> Unidade (UN, CX, KG, LT): "));
                if (un == null) System.out.println("   [!] Unidade inválida. Use: UN, CX, KG ou LT.");
            }

            double qtd = lerDouble(">> Quantidade: ");
            lista.itens.add(new ListaItem(desc, un, qtd));
        }

        if (lista.itens.isEmpty()) {
            System.out.println(">> ---Nenhum item adicionado, a lista não foi salva!---------");
            return;
        }

        // Remove lista antiga com mesmo nome se existir
        todasListas.removeIf(l -> l.nome.equalsIgnoreCase(lista.nome));
        todasListas.add(lista);
        salvarDados();
        System.out.println(">> ---Lista salva!---------");
    }


    static void shopping() {
        ListaCompras lista = selectList(false);
        if (lista == null) return;

        if (lista.itens.isEmpty()) {
            System.out.println("\n[!] Esta lista não possui itens.");
            return;
        }

        System.out.println("\n>> ---Fazer compras [" + lista.nome + "]---");

        List<ItemCompra> compra = new ArrayList<>();
        int total = lista.itens.size();

        for (int i = 0; i < total; i++) {
            ListaItem il = lista.itens.get(i);
            ItemCompra ic = new ItemCompra(il);

            System.out.println();
            System.out.printf(">> (%d/%d) Produto: %s %s %s%n",
                i + 1, total, il.descricao, qtdStr(il.quantidade), il.unidade);

            double qtd = lerDoubleComPadrao(
                ">> Quantidade [" + qtdStr(il.quantidade) + " " + il.unidade + "]: ",
                il.quantidade);
            ic.quantidadeComprada = qtd;

            double preco = lerDouble(">> Preço (0 = em falta): R$ ");

            if (preco == 0) {
                ic.emFalta = true;
                System.out.println("   [Em falta] - próximo item.");
            } else {
                ic.precoUnitario = preco;
                System.out.printf("   Total do item: R$ %.2f%n", ic.total());
            }

            compra.add(ic);
        }

        lista.compra = compra;
        lista.compraRealizada = true;
        salvarDados();

        System.out.println();
        System.out.println(">> ---Total------------------");
        System.out.printf(">> R$: %.2f%n", lista.totalCompra());
    }



    static void relatorio() {
        ListaCompras lista = selectList(true);
        if (lista == null) return;

        System.out.println("\n>> ---Relatório [" + lista.nome + "]---");
        System.out.println(">> Item, Descrição, Qtd, UN, Preço Unit., Total");
        System.out.println(">> " + "-".repeat(55));

        List<ItemCompra> compra = lista.compra;
        for (int i = 0; i < compra.size(); i++) {
            ItemCompra ic = compra.get(i);
            if (ic.emFalta) {
                System.out.printf(">> %d, %s, -, %s, [EM FALTA]%n",
                    i + 1, ic.item.descricao, ic.item.unidade);
            } else {
                System.out.printf(">> %d, %s, %s, %s, R$ %.2f, R$ %.2f%n",
                    i + 1, ic.item.descricao,
                    qtdStr(ic.quantidadeComprada),
                    ic.item.unidade,
                    ic.precoUnitario,
                    ic.total());
            }
        }

        System.out.println(">> " + "-".repeat(55));
        System.out.printf(">> 0, TOTAL, %s, UN, R$ %.2f%n",
            qtdStr(lista.totalQuantidade()), lista.totalCompra());
    }



    static ListaCompras selectList(boolean onlyWithStuff) {
        List<ListaCompras> filtradas = new ArrayList<>();
        for (ListaCompras l : todasListas) {
            if (!onlyWithStuff || l.compraRealizada) filtradas.add(l);
        }

        if (filtradas.isEmpty()) {
            System.out.println(onlyWithStuff
                ? "\n[!] Nenhuma compra realizada ainda. Use 'Fazer compras' primeiro Senhor."
                : "\n[!] Nenhuma lista cadastrada. Crie uma lista primeiro.");
            return null;
        }

        System.out.println("\nListas disponíveis:");
        for (int i = 0; i < filtradas.size(); i++) {
            ListaCompras l = filtradas.get(i);
            String status = l.compraRealizada ? " [compra realizada]" : "";
            System.out.printf("  %d. %s%s%n", i + 1, l.nome, status);
        }

        while (true) {
            String s = readLine(">> Selecione o número da lista: ");
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= filtradas.size()) return filtradas.get(n - 1);
            } catch (NumberFormatException ignored) {}
            System.out.println("   [!] Opção inválida.");
        }
    }
}