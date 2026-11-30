package br.edu.catolicasc.locafacil.config;

import br.edu.catolicasc.locafacil.entity.Categoria;
import br.edu.catolicasc.locafacil.entity.Cliente;
import br.edu.catolicasc.locafacil.entity.Filial;
import br.edu.catolicasc.locafacil.entity.Habilitacao;
import br.edu.catolicasc.locafacil.entity.Opcional;
import br.edu.catolicasc.locafacil.entity.Veiculo;
import br.edu.catolicasc.locafacil.repository.CategoriaRepository;
import br.edu.catolicasc.locafacil.repository.ClienteRepository;
import br.edu.catolicasc.locafacil.repository.FilialRepository;
import br.edu.catolicasc.locafacil.repository.OpcionalRepository;
import br.edu.catolicasc.locafacil.repository.VeiculoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Popula o banco vazio com dados de exemplo para demonstração. Desligue com locafacil.dados-iniciais=false. */
@Component
@ConditionalOnProperty(name = "locafacil.dados-iniciais", havingValue = "true", matchIfMissing = true)
public class DadosIniciais implements CommandLineRunner {

    private final CategoriaRepository categorias;
    private final FilialRepository filiais;
    private final OpcionalRepository opcionais;
    private final VeiculoRepository veiculos;
    private final ClienteRepository clientes;

    public DadosIniciais(CategoriaRepository categorias, FilialRepository filiais, OpcionalRepository opcionais,
                         VeiculoRepository veiculos, ClienteRepository clientes) {
        this.categorias = categorias;
        this.filiais = filiais;
        this.opcionais = opcionais;
        this.veiculos = veiculos;
        this.clientes = clientes;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (categorias.count() > 0) {
            return;
        }
        Categoria economico = categorias.save(categoria("Econômico", "119.90", "60.00", "500.00"));
        Categoria suv = categorias.save(categoria("SUV", "239.90", "120.00", "1500.00"));
        categorias.save(categoria("Executivo", "349.90", "180.00", "2500.00"));

        Filial centro = filiais.save(filial("Centro", "Jaraguá do Sul", "Av. Marechal Deodoro, 1000", "(47) 3370-0000"));
        Filial aeroporto = filiais.save(filial("Aeroporto", "Joinville", "Av. Santos Dumont, 9000", "(47) 3422-0000"));

        opcionais.save(opcional("GPS", "15.00"));
        opcionais.save(opcional("Cadeirinha infantil", "20.00"));
        opcionais.save(opcional("Seguro adicional", "45.00"));

        veiculos.save(veiculo("ABC1D23", "Fiat", "Argo", 2024, 12000, economico, centro));
        veiculos.save(veiculo("BRA2E19", "Hyundai", "HB20", 2023, 25400, economico, aeroporto));
        veiculos.save(veiculo("QWE4R56", "Jeep", "Compass", 2025, 3100, suv, centro));

        clientes.save(cliente("Ana Souza", "39053344705", "(47) 99123-4567", "Rua Reinoldo Rau, 50",
                "04512345678", "B", LocalDate.now().plusYears(3)));
        clientes.save(cliente("Carlos Lima", "52998224725", "(47) 98877-6655", "Rua Walter Marquardt, 300",
                "07788990011", "AB", LocalDate.now().plusYears(1)));
    }

    private static Categoria categoria(String nome, String diaria, String multa, String caucao) {
        Categoria c = new Categoria();
        c.setNome(nome);
        c.setValorDiaria(new BigDecimal(diaria));
        c.setValorMultaDia(new BigDecimal(multa));
        c.setCaucao(new BigDecimal(caucao));
        return c;
    }

    private static Filial filial(String nome, String cidade, String endereco, String telefone) {
        Filial f = new Filial();
        f.setNome(nome);
        f.setCidade(cidade);
        f.setEndereco(endereco);
        f.setTelefone(telefone);
        return f;
    }

    private static Opcional opcional(String nome, String valorDia) {
        Opcional o = new Opcional();
        o.setNome(nome);
        o.setValorDia(new BigDecimal(valorDia));
        return o;
    }

    private static Veiculo veiculo(String placa, String marca, String modelo, int ano, int km,
                                   Categoria categoria, Filial filial) {
        Veiculo v = new Veiculo();
        v.setPlaca(placa);
        v.setMarca(marca);
        v.setModelo(modelo);
        v.setAno(ano);
        v.setQuilometragem(km);
        v.setCategoria(categoria);
        v.setFilial(filial);
        return v;
    }

    private static Cliente cliente(String nome, String cpf, String telefone, String endereco,
                                   String cnh, String categoriaCnh, LocalDate validade) {
        Habilitacao h = new Habilitacao();
        h.setNumeroCnh(cnh);
        h.setCategoria(categoriaCnh);
        h.setValidade(validade);
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setCpf(cpf);
        c.setTelefone(telefone);
        c.setEndereco(endereco);
        c.setHabilitacao(h);
        return c;
    }
}
