package it.csa.sinergia.log.manager.repository;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

import java.io.Serializable;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ABSTRACT}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@NoRepositoryBean
public interface BaseAbstractRepository<T, ID extends Serializable> extends JpaRepository<T, ID>, JpaSpecificationExecutor<T> {

}