package com.testquack.api.resources;

import com.testquack.api.utils.FilterUtils;
import com.testquack.beans.Filter;
import com.testquack.beans.Organization;
import com.testquack.services.BaseService;
import com.testquack.services.OrganizationService;
import org.springframework.beans.factory.annotation.Autowired;
import ru.greatbit.whoru.auth.Session;
import ru.greatbit.whoru.auth.SessionProvider;
import ru.greatbit.whoru.jaxrs.Authenticable;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.Collection;

import static com.testquack.services.BaseService.CURRENT_ORGANIZATION_KEY;
import static com.testquack.services.BaseService.ORGANIZATIONS_KEY;
import static jakarta.ws.rs.core.Response.ok;

@Authenticable
@Path("/organization")
public class OrganizationResource extends BaseResource<Organization> {

    @Autowired
    private OrganizationService service;

    @Autowired
    private SessionProvider sessionProvider;

    @Override
    protected Filter initFilter(HttpServletRequest hsr) {
        return FilterUtils.initFilter(hsr);
    }

    @Override
    protected BaseService<Organization> getService() {
        return service;
    }

    @GET
    public Collection<Organization> findFiltered() {
        return getService().findFiltered(getUserSession(), null, initFilter(request));
    }

    @GET
    @Path("/{id}")
    public Organization findOne(@PathParam("id") String id) {
        return getService().findOne(getUserSession(), id, id);
    }

    @POST
    public Organization create(Organization entity) {
        entity = ((OrganizationService) getService()).createOrganization(getUserSession(), entity);

        Session session = getUserSession();
        session.getMetainfo().put(CURRENT_ORGANIZATION_KEY, entity.getId());
        session.getMetainfo().putIfAbsent(ORGANIZATIONS_KEY, new ArrayList<String>());
        ((Collection<Organization>)session.getMetainfo().get(ORGANIZATIONS_KEY)).add(
                new Organization().withName(entity.getName()).withId(entity.getId())
        );
        sessionProvider.replaceSession(session);

        return entity;
    }

    @PUT
    public Organization update(Organization entity) {
        return getService().save(getUserSession(), null, entity);
    }


    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        getService().delete(getUserSession(), null, id);
        return ok().build();
    }

}
