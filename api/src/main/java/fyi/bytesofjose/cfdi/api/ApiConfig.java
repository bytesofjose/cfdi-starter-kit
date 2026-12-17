package fyi.bytesofjose.cfdi.api;

import fyi.bytesofjose.cfdi.cancel.CfdiCancelService;
import fyi.bytesofjose.cfdi.pac.MockPacProvider;
import fyi.bytesofjose.cfdi.pac.PacProvider;
import fyi.bytesofjose.cfdi.pac.PacResult;
import fyi.bytesofjose.cfdi.stamp.CfdiStampService;
import fyi.bytesofjose.cfdi.stamp.CsdSealer;
import fyi.bytesofjose.cfdi.stamp.FolioStore;
import fyi.bytesofjose.cfdi.stamp.InMemoryReceptorCatalog;
import fyi.bytesofjose.cfdi.stamp.JdbcFolioStore;
import fyi.bytesofjose.cfdi.stamp.MockCsdSealer;
import fyi.bytesofjose.cfdi.stamp.ReceptorCatalog;
import fyi.bytesofjose.cfdi.stamp.Rfc;
import fyi.bytesofjose.cfdi.verify.CfdiVerifyService;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class ApiConfig {

    public static final String DEMO_RECEPTOR_RFC = "BBB020202BBB";

    @Bean
    public FolioStore folioStore(JdbcTemplate jdbc) {
        return new JdbcFolioStore(jdbc);
    }

    @Bean
    public PacProvider pacProvider() {
        return new MockPacProvider();
    }

    @Bean
    public CsdSealer csdSealer() {
        return new MockCsdSealer();
    }

    @Bean
    public ReceptorCatalog receptorCatalog() {
        Rfc demo = ((PacResult.Ok<Rfc>) Rfc.parse(DEMO_RECEPTOR_RFC)).value();
        return new InMemoryReceptorCatalog(Set.of(demo));
    }

    @Bean
    public CfdiStampService stampService(
            PacProvider pac, CsdSealer sealer, ReceptorCatalog catalog, FolioStore store) {
        return new CfdiStampService(pac, sealer, catalog, store);
    }

    @Bean
    public CfdiVerifyService verifyService(PacProvider pac) {
        return new CfdiVerifyService(pac);
    }

    @Bean
    public CfdiCancelService cancelService(PacProvider pac, FolioStore store) {
        return new CfdiCancelService(pac, store);
    }
}
