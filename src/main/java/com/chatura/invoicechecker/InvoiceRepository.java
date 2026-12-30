package com.chatura.invoicechecker;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.chatura.invoicechecker.model.Decision;
import com.chatura.invoicechecker.model.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findAllByOrderByIdDesc();

    List<Invoice> findByDecisionOrderByIdAsc(Decision decision);

    List<Invoice> findByFileHashOrderByIdAsc(String fileHash);

    @Query("select i from Invoice i where i.id <> :ownId and i.decision <> :ignored and ("
            + "i.fileHash = :fileHash or i.numberKey = :numberKey "
            + "or (i.vendorKey = :vendorKey and i.total = :total)) order by i.id")
    List<Invoice> findSimilar(@Param("ownId") Long ownId, @Param("ignored") Decision ignored,
                              @Param("fileHash") String fileHash, @Param("numberKey") String numberKey,
                              @Param("vendorKey") String vendorKey, @Param("total") BigDecimal total);
}
