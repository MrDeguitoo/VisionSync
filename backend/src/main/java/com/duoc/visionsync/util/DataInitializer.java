package com.duoc.visionsync.util;

import com.duoc.visionsync.model.entity.*;
import com.duoc.visionsync.model.enums.EstadoExamen;
import com.duoc.visionsync.model.enums.Ojo;
import com.duoc.visionsync.model.enums.Rol;
import com.duoc.visionsync.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PacienteRepository pacienteRepository;
    private final ExamenRepository examenRepository;
    private final DocumentoRepository documentoRepository;
    private final TipoInformeRepository tipoInformeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.uploads.dir}")
    private String uploadsDir;

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return; // Ya hay datos, no inicializar
        }

        // 1. Tipos de informe semilla (6 tipos)
        List<TipoInforme> tiposInforme = List.of(
                TipoInforme.builder().nombre("Agudeza visual").descripcion("Evaluación de la agudeza visual con y sin corrección").build(),
                TipoInforme.builder().nombre("Tonometría").descripcion("Medición de la presión intraocular").build(),
                TipoInforme.builder().nombre("Campimetría").descripcion("Estudio del campo visual").build(),
                TipoInforme.builder().nombre("Topografía corneal").descripcion("Mapa topográfico de la córnea").build(),
                TipoInforme.builder().nombre("Retinografía").descripcion("Fotografía del fondo de ojo").build(),
                TipoInforme.builder().nombre("Informe clínico general").descripcion("Informe oftalmológico general").build()
        );
        tipoInformeRepository.saveAll(tiposInforme);

        // 2. Usuarios semilla (4 roles)
        Usuario administrador = Usuario.builder()
                .email("admin@visionsync.test")
                .passwordHash(passwordEncoder.encode("demo1234"))
                .nombre("Administrador Demo")
                .rol(Rol.ADMINISTRADOR)
                .build();

        Usuario tecnologo = Usuario.builder()
                .email("tecnologo@visionsync.test")
                .passwordHash(passwordEncoder.encode("demo1234"))
                .nombre("Tecnólogo Médico Demo")
                .rol(Rol.TECNOLOGO)
                .build();

        Usuario medico = Usuario.builder()
                .email("medico@visionsync.test")
                .passwordHash(passwordEncoder.encode("demo1234"))
                .nombre("Dr. Médico Oftalmólogo Demo")
                .rol(Rol.MEDICO)
                .build();

        // 5 Pacientes
        Paciente paciente1 = Paciente.builder()
                .rut("11111111-1")
                .nombre("Paciente Ficticio Uno")
                .fechaNacimiento(LocalDate.of(1980, 5, 15))
                .build();

        Paciente paciente2 = Paciente.builder()
                .rut("22222222-2")
                .nombre("Paciente Ficticio Dos")
                .fechaNacimiento(LocalDate.of(1990, 8, 22))
                .build();

        Paciente paciente3 = Paciente.builder()
                .rut("33333333-3")
                .nombre("Paciente Ficticio Tres")
                .fechaNacimiento(LocalDate.of(1975, 3, 10))
                .build();

        Paciente paciente4 = Paciente.builder()
                .rut("44444444-4")
                .nombre("Paciente Ficticio Cuatro")
                .fechaNacimiento(LocalDate.of(1985, 12, 3))
                .build();

        Paciente paciente5 = Paciente.builder()
                .rut("55555555-5")
                .nombre("Paciente Ficticio Cinco")
                .fechaNacimiento(LocalDate.of(1995, 6, 18))
                .build();

        pacienteRepository.saveAll(List.of(paciente1, paciente2, paciente3, paciente4, paciente5));

        // Usuario paciente vinculado a paciente1 (tiene 3+ exámenes AUTORIZADOS)
        Usuario pacienteUser = Usuario.builder()
                .email("paciente@visionsync.test")
                .passwordHash(passwordEncoder.encode("demo1234"))
                .nombre("Paciente Ficticio Uno")
                .rol(Rol.PACIENTE)
                .pacienteId(paciente1.getId())
                .build();

        usuarioRepository.saveAll(List.of(administrador, tecnologo, medico, pacienteUser));

        // 3. Exámenes de prueba (al menos 8, usando los 6 tipos de informe, estados variados)
        var tipoAgudeza = tipoInformeRepository.findByNombre("Agudeza visual").orElseThrow();
        var tipoTonometria = tipoInformeRepository.findByNombre("Tonometría").orElseThrow();
        var tipoCampimetria = tipoInformeRepository.findByNombre("Campimetría").orElseThrow();
        var tipoTopografia = tipoInformeRepository.findByNombre("Topografía corneal").orElseThrow();
        var tipoRetinografia = tipoInformeRepository.findByNombre("Retinografía").orElseThrow();
        var tipoGeneral = tipoInformeRepository.findByNombre("Informe clínico general").orElseThrow();

        var examenes = List.of(
                // Paciente 1 (vinculado a paciente@visionsync.test) - 3+ AUTORIZADOS
                Examen.builder()
                        .paciente(paciente1)
                        .tipo("Agudeza Visual y Refracción")
                        .tipoInforme(tipoAgudeza)
                        .ojo(Ojo.AO)
                        .profesional("Dra. Ficticia")
                        .sucursal("Sucursal Centro")
                        .fechaHora(LocalDateTime.now().minusDays(10))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("AV: OD 20/20, OI 20/25. Refracción: OD -0.50/-0.25x180, OI -0.75/-0.50x175")
                        .datosInforme("{\"od\":\"20/20\",\"oi\":\"20/25\",\"refraccion_od\":\"-0.50/-0.25x180\",\"refraccion_oi\":\"-0.75/-0.50x175\"}")
                        .resultadoResumen("Agudeza visual buena en ambos ojos con leve miopía y astigmatismo.")
                        .build(),
                Examen.builder()
                        .paciente(paciente1)
                        .tipo("Tonometría")
                        .tipoInforme(tipoTonometria)
                        .ojo(Ojo.AO)
                        .profesional("Dr. Ficticio")
                        .sucursal("Sucursal Centro")
                        .fechaHora(LocalDateTime.now().minusDays(8))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("PIO: OD 14 mmHg, OI 15 mmHg. Dentro de límites normales.")
                        .datosInforme("{\"od\":14,\"oi\":15,\"metodo\":\"aplanación\"}")
                        .resultadoResumen("Presión intraocular normal en ambos ojos.")
                        .build(),
                Examen.builder()
                        .paciente(paciente1)
                        .tipo("Campimetría Computarizada")
                        .tipoInforme(tipoCampimetria)
                        .ojo(Ojo.OD)
                        .profesional("Dra. Ficticia")
                        .sucursal("Sucursal Norte")
                        .fechaHora(LocalDateTime.now().minusDays(5))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("Campo visual dentro de límites normales. Sin defectos significativos.")
                        .datosInforme("{\"indice_md\":-0.5,\"indice_psd\":1.2,\"fiabilidad\":\"buena\"}")
                        .resultadoResumen("Campo visual normal sin defectos glaucomatosos.")
                        .build(),
                Examen.builder()
                        .paciente(paciente1)
                        .tipo("Topografía Corneal")
                        .tipoInforme(tipoTopografia)
                        .ojo(Ojo.OI)
                        .profesional("Dr. Ficticio")
                        .sucursal("Sucursal Sur")
                        .fechaHora(LocalDateTime.now().minusDays(2))
                        .estado(EstadoExamen.REVISADO)
                        .observaciones("Astigmatismo regular leve. Simetría corneal conservada.")
                        .datosInforme("{\"k1\":43.5,\"k2\":44.2,\"astigmatismo\":0.75,\"eje\":90}")
                        .resultadoResumen("Topografía corneal dentro de normalidad con astigmatismo regular leve.")
                        .build(),

                // Paciente 2
                Examen.builder()
                        .paciente(paciente2)
                        .tipo("Retinografía")
                        .tipoInforme(tipoRetinografia)
                        .ojo(Ojo.OD)
                        .profesional("Dra. Ficticia")
                        .sucursal("Sucursal Centro")
                        .fechaHora(LocalDateTime.now().minusDays(7))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("Papila con relación excavación/disco 0.3. Vasos normales. Sin hemorragias ni exudados.")
                        .datosInforme("{\"excavacion_disco\":0.3,\"vasos\":\"normales\",\"hallazgos\":\"ninguno\"}")
                        .resultadoResumen("Fondo de ojo normal, papila saludable.")
                        .build(),
                Examen.builder()
                        .paciente(paciente2)
                        .tipo("Informe clínico general")
                        .tipoInforme(tipoGeneral)
                        .ojo(Ojo.AO)
                        .profesional("Dr. Ficticio")
                        .sucursal("Sucursal Norte")
                        .fechaHora(LocalDateTime.now().minusDays(3))
                        .estado(EstadoExamen.REVISADO)
                        .observaciones("Control rutinario. Sin patología ocular activa.")
                        .datosInforme("{\"diagnostico\":\"sin_patologia\",\"recomendacion\":\"control_anual\"}")
                        .resultadoResumen("Examen oftalmológico completo sin hallazgos patológicos.")
                        .build(),

                // Paciente 3
                Examen.builder()
                        .paciente(paciente3)
                        .tipo("Agudeza Visual y Refracción")
                        .tipoInforme(tipoAgudeza)
                        .ojo(Ojo.AO)
                        .profesional("Dra. Ficticia")
                        .sucursal("Sucursal Sur")
                        .fechaHora(LocalDateTime.now().minusDays(1))
                        .estado(EstadoExamen.PENDIENTE)
                        .observaciones("")
                        .datosInforme("{}")
                        .resultadoResumen("")
                        .build(),
                Examen.builder()
                        .paciente(paciente3)
                        .tipo("Tonometría y Curva de Tensión")
                        .tipoInforme(tipoTonometria)
                        .ojo(Ojo.AO)
                        .profesional("Dr. Ficticio")
                        .sucursal("Sucursal Centro")
                        .fechaHora(LocalDateTime.now().plusDays(1))
                        .estado(EstadoExamen.PENDIENTE)
                        .observaciones("")
                        .datosInforme("{}")
                        .resultadoResumen("")
                        .build(),

                // Paciente 4
                Examen.builder()
                        .paciente(paciente4)
                        .tipo("Campimetría")
                        .tipoInforme(tipoCampimetria)
                        .ojo(Ojo.OD)
                        .profesional("Dra. Ficticia")
                        .sucursal("Sucursal Norte")
                        .fechaHora(LocalDateTime.now().minusDays(15))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("Defecto arqueado superior nasal compatible con glaucomatopía incipiente.")
                        .datosInforme("{\"indice_md\":-4.2,\"indice_psd\":3.8,\"fiabilidad\":\"buena\",\"defecto\":\"arqueado_superior_nasal\"}")
                        .resultadoResumen("Posible daño campimétrico glaucomatoso incipiente en OD. Requiere seguimiento.")
                        .build(),

                // Paciente 5
                Examen.builder()
                        .paciente(paciente5)
                        .tipo("Topografía Corneal")
                        .tipoInforme(tipoTopografia)
                        .ojo(Ojo.OI)
                        .profesional("Dr. Ficticio")
                        .sucursal("Sucursal Sur")
                        .fechaHora(LocalDateTime.now().minusDays(12))
                        .estado(EstadoExamen.AUTORIZADO)
                        .observaciones("Topografía compatible con queratocono incipiente. Adelgazamiento corneal inferior.")
                        .datosInforme("{\"k_max\":48.5,\"indice_superficie\":1.8,\"adelgazamiento\":\"inferior\"}")
                        .resultadoResumen("Hallazgos sugestivos de queratocono incipiente en OI. Derivar a especialista.")
                        .build()
        );

        examenRepository.saveAll(examenes);

        // 4. Documentos sintéticos (PDF y PNG generados programáticamente)
        crearDocumentosSinteticos(examenes);
    }

    private void crearDocumentosSinteticos(List<Examen> examenes) {
        Path uploadPath = Paths.get(uploadsDir).toAbsolutePath();
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new RuntimeException("Error creando directorio uploads", e);
        }

        // Generar PDF sintético
        byte[] pdfContent = generarPdfSintetico();
        // Generar PNG sintético con BufferedImage
        byte[] pngContent = generarPngSintetico();

        // Asociar documentos a varios exámenes (alternando PDF y PNG)
        for (int i = 0; i < examenes.size(); i++) {
            Examen examen = examenes.get(i);
            // Asociar documento a los primeros 8 exámenes
            if (i >= 8) continue;

            boolean esPdf = i % 2 == 0;
            byte[] content = esPdf ? pdfContent : pngContent;
            String extension = esPdf ? ".pdf" : ".png";
            String mimeType = esPdf ? "application/pdf" : "image/png";
            String storedName = UUID.randomUUID() + extension;

            Path targetPath = uploadPath.resolve(storedName);
            try {
                Files.write(targetPath, content);
                // Verificar que el archivo existe realmente
                if (!Files.exists(targetPath) || Files.size(targetPath) == 0) {
                    throw new RuntimeException("Archivo no se creó correctamente: " + targetPath);
                }
            } catch (IOException e) {
                throw new RuntimeException("Error escribiendo archivo sintético: " + targetPath, e);
            }

            Documento documento = Documento.builder()
                    .examen(examen)
                    .nombreArchivo("informe_" + examen.getTipo().replace(" ", "_") + extension)
                    .tipoMime(mimeType)
                    .ruta(targetPath.toString())
                    .descripcionAccesible("Informe de " + examen.getTipo() + " para " + examen.getPaciente().getNombre())
                    .build();

            documentoRepository.save(documento);
            examen.setDocumentoId(documento.getId());
        }
    }

    private byte[] generarPdfSintetico() {
        // PDF mínimo válido escrito a mano
        return "%PDF-1.4\n1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R >>\nendobj\n4 0 obj\n<< /Length 58 >>\nstream\nBT /F1 12 Tf 100 700 Td (Informe VisionSync - Datos ficticios) Tj ET\nendstream\nendobj\nxref\n0 5\n0000000000 65535 f \n0000000009 00000 n \n0000000058 00000 n \n0000000115 00000 n \n0000000216 00000 n \ntrailer\n<< /Size 5 /Root 1 0 R >>\nstartxref\n312\n%%EOF".getBytes();
    }

    private byte[] generarPngSintetico() {
        try {
            // PNG 100x100 con BufferedImage/ImageIO - gráfico simple de ejemplo
            int width = 100;
            int height = 100;
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = image.createGraphics();

            // Fondo transparente
            g2d.setComposite(AlphaComposite.Clear);
            g2d.fillRect(0, 0, width, height);
            g2d.setComposite(AlphaComposite.SrcOver);

            // Dibujar un círculo azul (simulando un ojo)
            g2d.setColor(new Color(0, 100, 200, 200));
            g2d.fillOval(20, 20, 60, 60);

            // Dibujar pupila negra
            g2d.setColor(new Color(0, 0, 0, 255));
            g2d.fillOval(40, 40, 20, 20);

            // Texto "VS"
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.drawString("VS", 42, 55);

            g2d.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error generando PNG sintético", e);
        }
    }
}