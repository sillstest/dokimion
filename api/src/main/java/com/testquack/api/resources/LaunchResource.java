package com.testquack.api.resources;

import com.testquack.api.utils.APIValidation;
import com.testquack.beans.FailureDetails;
import com.testquack.beans.Launch;
import com.testquack.beans.LaunchStatistics;
import com.testquack.beans.LaunchStatus;
import com.testquack.beans.LaunchTestCase;
import com.testquack.beans.LaunchTestcaseStats;
import com.testquack.beans.TestSuite;
import com.testquack.beans.TestcaseFilter;
import com.testquack.launcher.Launcher;
import com.testquack.services.BaseService;
import com.testquack.services.LaunchService;

import org.springframework.beans.factory.annotation.Autowired;
import ru.greatbit.plow.PluginsContainer;
import ru.greatbit.whoru.jaxrs.Authenticable;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static java.lang.String.format;
import static org.apache.commons.lang3.StringUtils.isEmpty;

@Authenticable
@Path("/{projectId}/launch")
public class LaunchResource extends BaseCrudResource<Launch> {

    @Autowired
    private LaunchService service;

    @Autowired
    private PluginsContainer pluginsContainer;

    @Override
    protected BaseService<Launch> getService() {
        return service;
    }

    @POST
    @Path("/{launchId}/{testcaseUUID}/status/{status}")
    public LaunchTestCase updateLaunchTestCaseStatus(
            @PathParam("projectId") String projectId,
            @PathParam("launchId") String launchId,
            @PathParam("testcaseUUID") String testcaseUUID,
            @PathParam("status") LaunchStatus status,
            FailureDetails failureDetails) throws Exception {

System.out.println("LaunchResource::updateLaunchTestCaseStatus - launch id: " + launchId);
System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            projectId) == false) {

            System.out.println("LaunchResource::updateLaunchTestCaseStatus: checkProjectId returned FALSE - did NOT find project id");
            System.out.flush();


            LaunchTestCase lt = null;
            return lt;
        }
System.out.println("LaunchResource::updateLaunchTestCaseStatus - successful checkProjectId");
System.out.flush();

        if (APIValidation.checkLaunchIdNTestCaseUUID(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            projectId,
            launchId,
            testcaseUUID) == false) {

            System.out.println("LaunchResource::updateLaunchTestCaseStatus: checkLaunchIdNTestCaseUUID returned FALSE - did NOT find testcaseUUID");
            System.out.flush();


            LaunchTestCase lt = null;
            return lt;
        }
System.out.println("LaunchResource::updateLaunchTestCaseStatus - successful checkLaunchIdNTestCaseUUID");
System.out.flush();

        return service.updateLaunchTestCaseStatus(request, getUserSession(), projectId, launchId, testcaseUUID, status, failureDetails);
    }

    @GET
    @Path("/statistics")
    public Map<String, LaunchStatistics> getLaunchesStatistics(@PathParam("projectId") String projectId) throws Exception {

System.out.println("LaunchResource::getLaunchesStatistics - project id: " + projectId);
System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            projectId) == false) {

            System.out.println("LaunchResource::getLaunchStatistics: checkProjectId returned FALSE - did NOT find project id");
            System.out.flush();

            Map<String, LaunchStatistics> ls = null;
            return ls;
        }

        Map<String, LaunchStatistics> rs = service.getLaunchesStatistics(getUserSession(), projectId, initFilter(request));
	System.out.println("LaunchResource - after call to service.getLaunchStatistics");
	for (Map.Entry<String, LaunchStatistics> entry : rs.entrySet()) {
	   System.out.println("Key: " + entry.getKey() + ", Value: " + entry.getValue());
	}
System.out.flush();

        return rs;
        //return service.getLaunchesStatistics(getUserSession(), projectId, initFilter(request));
    }

    @GET
    @Path("/heatmap")
    public Collection<LaunchTestcaseStats> getLaunchTestcasesHeatMap(
                                                                     @PathParam("projectId") String projectId,
                                                                     @QueryParam("statsTopLimit") int statsTopLimit) throws Exception {

System.out.println("LaunchResource::getLaunchTestcasesHeatMap - project id: " + projectId);
System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            projectId) == false) {

            System.out.println("LaunchResource::getLaunchTestcasesHeatMap: checkProjectId returned FALSE - did NOT find project id");
            System.out.flush();

            Collection<LaunchTestcaseStats> ls = null;
            return ls;
        }


        return service.getTestCasesHeatMap(getUserSession(), projectId, initFilter(request), statsTopLimit);
    }


    @Override
    public Launch create(String projectId, Launch launch) {

System.out.println("LaunchResource::create - project id, launch: " + projectId + ", " + launch);
System.out.flush();

        if (APIValidation.checkProjectId(getService().getMongoReplicaSet(),
            getService().getMongoUsername(),
            getService().getMongoPassword(),
            getService().getMongoDBName(),
            projectId) == false) {

            System.out.println("LaunchResource::create: checkProject returned FALSE - did NOT find project id");
            System.out.flush();


            Launch laun = null;
            return laun;
        }

        if (launch.getEnvironments().isEmpty()) {
            return create(projectId, Collections.singletonList(launch)).get(0);
        }
        final String launchGroup = UUID.randomUUID().toString();
        List<Launch> launchesToCreate = launch.getEnvironments().stream().map(environment -> {
            Launch launchToCreate = (Launch) new Launch().withTestSuite(new TestSuite().withFilter(new TestcaseFilter()));
            launch.copyTo(launchToCreate);
            launchToCreate.setLaunchGroup(launchGroup);
            launchToCreate.setEnvironment(environment);
            launchToCreate.setName(format("%s - [%s]", launch.getName(), environment));
            return launchToCreate;
        }).collect(Collectors.toList());
        return create(projectId, launchesToCreate).get(0);
    }

    private List<Launch> create(String projectId, List<Launch> launches) {
        List<Launch> createdLaunches = new ArrayList<>(launches.size());
        launches.forEach(launch -> {
            if (launch.getLauncherConfig() != null && launch.getLauncherConfig().getLauncherId() != null) {
                Launcher launcher = pluginsContainer.getPlugin(Launcher.class, launch.getLauncherConfig().getLauncherId());
                //Create launch to have an id in launcher
                if (launcher.isToCreateLaunch()) {
                    launch = super.create(projectId, launch);
                }
                try {
                    launcher.launch(launch, projectId, request);
                    //Update launch with enriched data from launcher
                    if (launcher.isToCreateLaunch()) {
                        launch = super.update(projectId, launch);
                    }
                    createdLaunches.add(launch);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            } else {
                launch = super.create(projectId, launch);
                createdLaunches.add(launch);
            }
        });
        return createdLaunches;
    }

    @POST
    @Path("/{launchId}/restart")
    public Launch restartLaunch(
            @PathParam("projectId") String projectId,
            @PathParam("launchId") String launchId,
            @QueryParam("failedOnly") boolean failedOnly,
            Launch launch) {
        return create(projectId, service.cleanLaunchForRestart(getUserSession(), projectId, launch, failedOnly));
    }

}

