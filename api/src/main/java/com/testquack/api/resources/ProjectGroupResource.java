package com.testquack.api.resources;

import com.testquack.beans.Filter;
import com.testquack.beans.ProjectGroup;
import com.testquack.services.BaseService;
import com.testquack.services.ProjectGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import ru.greatbit.whoru.jaxrs.Authenticable;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import java.util.Collection;

import static jakarta.ws.rs.core.Response.ok;

@Authenticable
@Path("/project-group")
public class ProjectGroupResource extends BaseResource<ProjectGroup> {

    @Autowired
    private ProjectGroupService service;

    @Override
    protected Filter initFilter(HttpServletRequest hsr) {
        return new Filter();
    }

    @Override
    protected BaseService<ProjectGroup> getService() {
        return service;
    }

    @GET
    public Collection<ProjectGroup> findFiltered() {
        return getService().findFiltered(getUserSession(), null, initFilter(request));
    }

    @GET
    @Path("/{id}")
    public ProjectGroup findOne(@PathParam("id") String id) {
        return getService().findOne(getUserSession(), null, id);
    }

    @POST
    public ProjectGroup create(ProjectGroup entity) {
        entity.setId(null);
        return getService().save(getUserSession(), null, entity);
    }

    @PUT
    public ProjectGroup update(ProjectGroup entity) {
        return getService().save(getUserSession(), null, entity);
    }


    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        getService().delete(getUserSession(), null, id);
        return ok().build();
    }

}
