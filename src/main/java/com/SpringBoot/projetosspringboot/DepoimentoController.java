
package com.SpringBoot.projetosspringboot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;


@RestController
@RequestMapping("/depoimentos")
public class DepoimentoController {

    private final ObjectMapper mapper;

    public DepoimentoController(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    // Diretório onde serão armazenados os arquivos
    @Value("${DEPOIMENTOS_DIR:./dados/depoimentos}")
    private String diretorio;

    private Path pasta() {
        return Path.of(diretorio);
    }

    private Path arquivoJson() {
        return pasta().resolve("depoimentos.json");
    }

    private Path pastaFotos() {
        return pasta().resolve("fotos");
    }

    // Inicializar diretórios e cadastrar os depoimentos antigos
    @PostConstruct
    public void inicializar() throws IOException {

    Files.createDirectories(pasta());
    Files.createDirectories(pastaFotos());

    // Criar o arquivo JSON se ainda não existir
    if (!Files.exists(arquivoJson())) {

        salvarTodos(depoimentosIniciais());

        return;
    }

    // Ler os registros existentes
    List<Depoimento> atuais = lerTodos();

    if (atuais == null) {
        atuais = new ArrayList<>();
    } else {
        atuais = new ArrayList<>(atuais);
    }

    // Obter os três depoimentos antigos
    List<Depoimento> iniciais = depoimentosIniciais();

    boolean alterou = false;

    // Conferir individualmente os três registros
    for (Depoimento inicial : iniciais) {

        Depoimento atual = atuais.stream()
            .filter(d -> d != null
                    && inicial.getId().equals(d.getId()))
            .findFirst()
            .orElse(null);

        // Se o registro não existir, acrescentar
        if (atual == null) {

            atuais.add(inicial);
            alterou = true;

        } else {

            // Preencher somente os campos vazios
            if (atual.getNome() == null
                    || atual.getNome().isBlank()) {

                atual.setNome(inicial.getNome());
                alterou = true;
            }

            if (atual.getTexto() == null
                    || atual.getTexto().isBlank()) {

                atual.setTexto(inicial.getTexto());
                alterou = true;
            }

            if (atual.getFoto() == null
                    || atual.getFoto().isBlank()) {

                atual.setFoto(inicial.getFoto());
                alterou = true;
            }
        }
    }

    // Salvar somente se houve alguma alteração
    if (alterou) {
        salvarTodos(atuais);
    }
    }

    // Depoimentos iniciais do site
    private List<Depoimento> depoimentosIniciais() {

    return List.of(

        new Depoimento(
            1,
            "Cliente de Eventos",
            "As fotos do nosso casamento ficaram maravilhosas! "
            + "Cada detalhe foi registrado com muito carinho.",
            "https://images.unsplash.com/photo-1494790108377-be9c29b29330"
        ),

        new Depoimento(
            2,
            "Cliente de Estúdio",
            "Adorei a experiência no estúdio. "
            + "O resultado ficou muito profissional "
            + "e superou minhas expectativas.",
            "https://images.unsplash.com/photo-1500648767791-00dcc994a43e"
        ),

        new Depoimento(
            3,
            "Cliente de Pré-Eventos",
            "Nosso pré-wedding ficou incrível! "
            + "As fotografias conseguiram transmitir "
            + "exatamente nossa felicidade.",
            "https://images.unsplash.com/photo-1534528741775-53994a69daeb"
        )

    );
    }

    // Ler os depoimentos do arquivo JSON
    private synchronized List<Depoimento> lerTodos()
            throws IOException {

        return mapper.readValue(
            arquivoJson().toFile(),
            new TypeReference<List<Depoimento>>() {}
        );
    }

    // Salvar os depoimentos no arquivo JSON
    private synchronized void salvarTodos(List<Depoimento> lista)
            throws IOException {

        mapper.writerWithDefaultPrettyPrinter()
              .writeValue(arquivoJson().toFile(), lista);
    }

    // Verificar se o fotógrafo está autenticado como administrador
    private boolean administrador(HttpSession session) {

        return session.getAttribute("fotografiaAdmin") != null;
    }

    // 1. LISTAR DEPOIMENTOS PÚBLICOS
    @GetMapping
    public List<Depoimento> listar() throws IOException {

        return lerTodos().stream()
            .filter(d -> d.getNome() != null
                      && !d.getNome().isBlank()
                      && d.getTexto() != null
                      && !d.getTexto().isBlank())
            .toList();
    }

    // 2. LISTAR OS TRÊS REGISTROS NO PAINEL ADMINISTRATIVO
    @GetMapping("/admin")
    public ResponseEntity<?> listarAdmin(HttpSession session)
            throws IOException {

        if (!administrador(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Acesso não autorizado.");
        }

        return ResponseEntity.ok(lerTodos());
    }

    // 3. ATUALIZAR NOME E COMENTÁRIO
    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(
            @PathVariable Integer id,
            @RequestBody Depoimento dados,
            HttpSession session) throws IOException {

        if (!administrador(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Acesso não autorizado.");
        }

        if (id < 1 || id > 3) {
            return ResponseEntity.badRequest()
                    .body("Identificação de depoimento inválida.");
        }

        if (dados.getNome() == null || dados.getNome().isBlank()
                || dados.getTexto() == null || dados.getTexto().isBlank()) {

            return ResponseEntity.badRequest()
                    .body("Informe o nome e o comentário do cliente.");
        }

        if (dados.getNome().length() > 100
                || dados.getTexto().length() > 1000) {

            return ResponseEntity.badRequest()
                    .body("O nome ou comentário ultrapassou o limite permitido.");
        }

        List<Depoimento> lista = lerTodos();

        Depoimento atual = lista.stream()
            .filter(d -> d != null && id.equals(d.getId()))
            .findFirst()
            .orElse(null);

        if (atual == null) {
            return ResponseEntity.notFound().build();
        }

        atual.setNome(dados.getNome().trim());
        atual.setTexto(dados.getTexto().trim());

        salvarTodos(lista);

        return ResponseEntity.ok(atual);
    }

    // 4. RECEBER FOTOGRAFIA DO CLIENTE
    @PostMapping("/{id}/foto")
    public ResponseEntity<?> enviarFoto(
            @PathVariable Integer id,
            @RequestParam("foto") MultipartFile foto,
            HttpSession session) throws IOException {

        if (!administrador(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Acesso não autorizado.");
        }

        if (id < 1 || id > 3) {
            return ResponseEntity.badRequest()
                    .body("Identificação de depoimento inválida.");
        }

        if (foto.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Selecione uma fotografia.");
        }

        if (foto.getSize() > 5 * 1024 * 1024) {
            return ResponseEntity.badRequest()
                    .body("A fotografia deve ter no máximo 5 MB.");
        }

        String tipo = foto.getContentType();

        String extensao;

        if ("image/jpeg".equalsIgnoreCase(tipo)) {
            extensao = ".jpg";
        } else if ("image/png".equalsIgnoreCase(tipo)) {
            extensao = ".png";
        } else if ("image/webp".equalsIgnoreCase(tipo)) {
            extensao = ".webp";
        } else {
            return ResponseEntity.badRequest()
                    .body("Formato permitido: JPG, PNG ou WEBP.");
        }

        List<Depoimento> lista = lerTodos();

        Depoimento atual = lista.stream()
            .filter(d -> d.getId().equals(id))
            .findFirst()
            .orElse(null);

        if (atual == null) {
            return ResponseEntity.notFound().build();
        }

        String nomeArquivo = UUID.randomUUID() + extensao;

        Path destino = pastaFotos().resolve(nomeArquivo);

        Files.copy(foto.getInputStream(), destino);

        atual.setFoto("/depoimentos/imagens/" + nomeArquivo);

        salvarTodos(lista);

        return ResponseEntity.ok(atual);
    }

    // 5. DISPONIBILIZAR FOTOGRAFIAS
    @GetMapping("/imagens/{nome:.+}")
    public ResponseEntity<Resource> buscarFoto(
            @PathVariable String nome) throws IOException {

        if (!nome.matches(
                "[a-f0-9-]{36}\\.(jpg|png|webp)")) {

            return ResponseEntity.badRequest().build();
        }

        Path caminho = pastaFotos()
                .resolve(nome)
                .normalize();

        if (!caminho.startsWith(pastaFotos().normalize())
                || !Files.exists(caminho)) {

            return ResponseEntity.notFound().build();
        }

        Resource recurso = new UrlResource(caminho.toUri());

        String tipo = Files.probeContentType(caminho);

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;

        if (tipo != null) {
            mediaType = MediaType.parseMediaType(tipo);
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                .body(recurso);
    }
}
