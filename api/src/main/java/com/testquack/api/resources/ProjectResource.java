package com.testquack.api.resources;

import com.testquack.api.utils.APIValidation;
import com.testquack.api.utils.FilterUtils;
import com.testquack.beans.Filter;
import com.testquack.beans.Project;
import com.testquack.services.BaseService;
import com.testquack.services.ProjectService;
import org.springframework.beans.factory.annotation.Autowired;
import ru.greatbit.whoru.jaxrs.Authenticable;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import java.util.Collection;

import static jakarta.ws.rs.core.Response.ok;

@Authenticable
@Path("/project")
public class ProjectResource extends BaseResource<Project> {

    @Autowired
    private ProjectService service;

    @Override
    protected Filter initFilter(HttpServletRequest hsr) {
        return FilterUtils.initFilter(hsr);
    }

    @Override
    protected BaseService<Project> getService() {
        return service;
    }

    @GET
    public Collection<Project> findFiltered() {
        return getService().findFiltered(getUserSession(), null, initFilter(request));
    }

    @GET
    @Path("/{id}")
    public Project findOne(@PathParam("id") String id) {

        System.out.println("ProjectResource::findOne: id: " + id);
        System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
                                    getService().getMongoUsername(),
                                    getService().getMongoPassword(),
                                    getService().getMongoDBName(),
                                    id) == false) {

System.out.println("ProjectResource::findOne: checkProject returned FALSE");
System.out.flush();

           return null;
        }
        return getService().findOne(getUserSession(), null, id);
    }

    @POST
    public Project create(Project entity) {
        ProjectService service = (ProjectService) getService();
System.out.println("ProjectResource:create - project entity: " + entity);
System.out.println("ProjectResource.create - getUserSession: " + getUserSession());
System.out.flush();
        return service.createProject(getUserSession(), entity);
    }

    @PUT
    public Project update(Project entity) {
System.out.println("ProjectResource::update - project: " + entity);
System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            entity.getId()) == false) {

            System.out.println("ProjectResource::findOne: checkProject returned FALSE");
            System.out.flush();

            return null;
        }
        return getService().save(getUserSession(), null, entity);
    }


    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            id) == false) {

            System.out.println("ProjectResource::delete: checkProject returned FALSE");
            System.out.flush();

            return null;
        }
        getService().delete(getUserSession(), null, id);
        return ok().build();
    }

}
